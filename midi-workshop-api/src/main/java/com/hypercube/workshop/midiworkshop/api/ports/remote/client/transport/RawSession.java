package com.hypercube.workshop.midiworkshop.api.ports.remote.client.transport;

import com.hypercube.workshop.midiworkshop.api.CustomMidiEvent;
import com.hypercube.workshop.midiworkshop.api.errors.RemoteDeviceError;
import com.hypercube.workshop.midiworkshop.api.ports.remote.client.NetworkClientSession;
import com.hypercube.workshop.midiworkshop.api.ports.remote.msg.CloseSessionNetworkMessage;
import com.hypercube.workshop.midiworkshop.api.ports.remote.msg.MidiNetworkMessage;
import com.hypercube.workshop.midiworkshop.api.ports.remote.msg.NetWorkMessageOrigin;
import com.hypercube.workshop.midiworkshop.api.ports.remote.msg.NetworkMessage;
import com.hypercube.workshop.midiworkshop.api.ports.remote.msg.OpenSesssionNetworkMessage;
import lombok.extern.slf4j.Slf4j;

import java.io.ByteArrayOutputStream;
import java.io.Closeable;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.SocketAddress;
import java.net.UnknownHostException;

/**
 * Direct TCP+UDP session. This is the historical {@code NetworkMidiOutPort} connection logic
 * moved behind {@link MidiSession}: UDP is the fast path, TCP is the reliable path, the server
 * orders and deduplicates the packets.
 */
@Slf4j
public class RawSession extends AbstractMidiSession {
    public static final int MAX_UDP_PACKET_SIZE = 65507;
    private static final int CONNECTION_TIMEOUT_MS = 2000;
    private static final long RECONNECT_DELAY_MS = 500;

    private volatile RawConnection connection;
    private volatile Thread listener;
    private volatile long generation;

    RawSession(RawTransport transport, SessionParameters parameters, MidiSessionListener listener) {
        super(transport, parameters, listener);
    }

    @Override
    protected NetWorkMessageOrigin origin() {
        return NetWorkMessageOrigin.BOTH;
    }

    @Override
    public void open() {
        long currentGeneration = ++generation;
        RawConnection opened = openConnection(false);
        clientSession = opened.session();
        connection = opened;
        startListener(opened, currentGeneration);
        try {
            sendViaTCP(opened, new OpenSesssionNetworkMessage(NetWorkMessageOrigin.TCP, networkId, password));
        } catch (IOException | RuntimeException e) {
            closePhysical(opened);
            connection = null;
            interruptListener();
            throw new RemoteDeviceError("Unable to open session on " + definition + ": " + e.getMessage(), e);
        }
    }

    @Override
    public boolean isConnected() {
        RawConnection current = connection;
        return current != null && !current.clientTCPSocket().isClosed();
    }

    @Override
    public void sendMidi(CustomMidiEvent event) {
        RawConnection current = connection;
        if (current == null || current.clientTCPSocket().isClosed()) {
            log.debug("Connection to {} is being restored, MIDI event dropped", definition);
            return;
        }
        try {
            MidiNetworkMessage msg = new MidiNetworkMessage(NetWorkMessageOrigin.BOTH, networkId,
                    current.session().getNextPacketId(), event);
            sendViaTCPAndUDP(current, msg);
        } catch (IOException | RuntimeException e) {
            // Closing the socket wakes up the listener, which then reconnects.
            closePhysical(current);
            throw new RemoteDeviceError("Unable to send MIDI message to %s: %s".formatted(definition, e.getMessage()), e);
        }
    }

    @Override
    protected void doClose() {
        long currentGeneration = ++generation;
        RawConnection current = connection;
        if (current != null && !terminal.get()) {
            try {
                sendViaTCP(current, new CloseSessionNetworkMessage(NetWorkMessageOrigin.TCP, networkId));
            } catch (IOException | RuntimeException e) {
                log.debug("Unable to send close session to {}: {}", definition, e.getMessage());
            }
        }
        interruptListener();
        closePhysical(current);
        connection = null;
        log.info("Close network connection from {} (generation {})", definition, currentGeneration);
    }

    private void interruptListener() {
        Thread current = listener;
        listener = null;
        if (current != null && current != Thread.currentThread()) {
            current.interrupt();
        }
    }

    private RawConnection openConnection(boolean reconnecting) {
        DatagramSocket clientUDPSocket = null;
        Socket clientTCPSocket = null;
        InetAddress address = null;
        try {
            if (reconnecting) {
                log.debug("Open connection towards {}...", definition);
            } else {
                log.info("Open connection towards {}...", definition);
            }
            address = resolveHostIP();
            clientUDPSocket = new DatagramSocket();
            clientTCPSocket = new Socket();
            clientTCPSocket.setKeepAlive(true);
            clientTCPSocket.setTcpNoDelay(true);
            SocketAddress socketAddress = new InetSocketAddress(address, transport.getPort());
            clientTCPSocket.connect(socketAddress, CONNECTION_TIMEOUT_MS);
            OutputStream tcpOutputStream = clientTCPSocket.getOutputStream();
            InputStream tcpInputStream = clientTCPSocket.getInputStream();
            return new RawConnection(new NetworkClientSession(), address, clientUDPSocket, clientTCPSocket,
                    tcpOutputStream, tcpInputStream);
        } catch (IOException e) {
            closeQuietly(clientTCPSocket);
            if (clientUDPSocket != null) {
                clientUDPSocket.close();
            }
            String ip = address == null ? transport.getHost() : address.toString();
            throw new RemoteDeviceError("Unable to connect to %s (ip: %s)".formatted(definition, ip), e);
        }
    }

    private void startListener(RawConnection first, long currentGeneration) {
        Thread thread = new Thread(() -> listenNetworkMessages(first, currentGeneration),
                "NetworkMidiOutPort-listener-" + definition);
        thread.setDaemon(true);
        listener = thread;
        thread.start();
    }

    private boolean isListenerActive(long currentGeneration) {
        return canReconnect() && generation == currentGeneration;
    }

    /**
     * Wait for incoming messages and push them to the port listener. When the connection is lost
     * the session stays open and retries until the server accepts a new connection or the session
     * becomes terminal (graceful close or rejection).
     */
    private void listenNetworkMessages(RawConnection current, long currentGeneration) {
        while (isListenerActive(currentGeneration)) {
            try {
                for (; ; ) {
                    NetworkMessage msg = NetworkMessage.deserialize(NetWorkMessageOrigin.TCP, current.tcpInputStream());
                    handleInbound(msg);
                    if (!isListenerActive(currentGeneration)) {
                        return;
                    }
                }
            } catch (Exception e) {
                if (!isListenerActive(currentGeneration)) {
                    log.debug("Network listener for remote device {} stopped: {}", definition, e.getMessage());
                    break;
                }
                log.warn("Network connection to {} lost: {}", definition, e.getMessage());
            }
            closePhysical(current);
            if (!isListenerActive(currentGeneration)) {
                break;
            }
            current = reconnect(currentGeneration);
            if (current == null) {
                break;
            }
        }
        log.info("Network listener for remote device {} terminated", definition);
    }

    private RawConnection reconnect(long currentGeneration) {
        int attempt = 0;
        while (isListenerActive(currentGeneration)) {
            attempt++;
            try {
                if (attempt == 1) {
                    log.info("Reconnecting to {}...", definition);
                } else {
                    log.debug("Reconnecting to {} (attempt {})...", definition, attempt);
                }
                RawConnection opened = openConnection(true);
                if (!isListenerActive(currentGeneration)) {
                    closePhysical(opened);
                    return null;
                }
                clientSession = opened.session();
                connection = opened;
                try {
                    sendViaTCP(opened, new OpenSesssionNetworkMessage(NetWorkMessageOrigin.TCP, networkId, password));
                } catch (IOException | RuntimeException e) {
                    closePhysical(opened);
                    connection = null;
                    throw e;
                }
                if (!isListenerActive(currentGeneration)) {
                    closePhysical(opened);
                    connection = null;
                    return null;
                }
                log.info("Reconnected to {} (attempt {})", definition, attempt);
                return opened;
            } catch (Exception e) {
                log.debug("Unable to reconnect to {} (attempt {}): {}", definition, attempt, e.getMessage());
                try {
                    Thread.sleep(RECONNECT_DELAY_MS);
                } catch (InterruptedException ie) {
                    Thread.currentThread()
                            .interrupt();
                    return null;
                }
            }
        }
        return null;
    }

    private void closePhysical(RawConnection current) {
        if (current == null) {
            return;
        }
        closeQuietly(current.tcpOutputStream());
        closeQuietly(current.tcpInputStream());
        closeQuietly(current.clientTCPSocket());
        try {
            current.clientUDPSocket()
                    .close();
        } catch (RuntimeException e) {
            log.debug("Unable to close UDP socket for {}", definition, e);
        }
    }

    private void closeQuietly(Closeable closeable) {
        if (closeable == null) {
            return;
        }
        try {
            closeable.close();
        } catch (IOException e) {
            log.debug("Unable to close resource for {}", definition, e);
        }
    }

    private InetAddress resolveHostIP() {
        try {
            return InetAddress.getByName(transport.getHost());
        } catch (UnknownHostException e) {
            throw new RemoteDeviceError("Unable to resolve IP for host " + transport.getHost(), e);
        }
    }

    private void sendViaTCPAndUDP(RawConnection current, NetworkMessage msg) throws IOException {
        try {
            sendViaUDP(current, msg);
        } catch (Exception e) {
            log.warn("Unable to send packet via UDP to {}: {}", definition, e.getMessage());
        }
        sendViaTCP(current, msg);
    }

    private void sendViaTCP(RawConnection current, NetworkMessage msg) throws IOException {
        synchronized (current.tcpOutputStream()) {
            OutputStream out = current.tcpOutputStream();
            msg.serialize(out);
            out.flush();
        }
    }

    private void sendViaUDP(RawConnection current, NetworkMessage msg) throws IOException {
        try (ByteArrayOutputStream outputStream = new ByteArrayOutputStream()) {
            msg.serialize(outputStream);
            byte[] payload = outputStream.toByteArray();
            if (payload.length <= MAX_UDP_PACKET_SIZE) {
                DatagramSocket socket = current.clientUDPSocket();
                synchronized (socket) {
                    socket.send(new DatagramPacket(payload, payload.length, current.inetAddress(), transport.getPort()));
                }
            } else {
                log.warn("Packet size {} exceed max UDP size {}, use only TCP...", payload.length, MAX_UDP_PACKET_SIZE);
            }
        }
    }

    private record RawConnection(NetworkClientSession session, InetAddress inetAddress, DatagramSocket clientUDPSocket,
                                 Socket clientTCPSocket, OutputStream tcpOutputStream, InputStream tcpInputStream) {
    }
}
