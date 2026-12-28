package com.hypercube.workshop.midiworkshop.api.ports.remote.client.transport;

import com.hypercube.workshop.midiworkshop.api.CustomMidiEvent;
import com.hypercube.workshop.midiworkshop.api.errors.RemoteDeviceError;
import com.hypercube.workshop.midiworkshop.api.ports.remote.NetworkTiming;
import com.hypercube.workshop.midiworkshop.api.ports.remote.client.NetworkClientSession;
import com.hypercube.workshop.midiworkshop.api.ports.remote.msg.ClockTempoNetworkMessage;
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
import java.util.ArrayDeque;
import java.util.Deque;

/**
 * Direct TCP+UDP session. UDP is the low-latency path and TCP is the reliable path. Every MIDI
 * event (SysEx included) is sent on both paths when its serialized frame fits in a UDP datagram;
 * larger frames use TCP only. A dedicated writer drains TCP asynchronously so a congested TCP
 * connection can never slow down the source thread or the UDP path.
 */
@Slf4j
public class RawSession extends AbstractMidiSession {
    public static final int MAX_UDP_PACKET_SIZE = 65507;
    private static final int CONNECTION_TIMEOUT_MS = 2000;
    private static final long RECONNECT_DELAY_MS = 500;
    private static final int MAX_TCP_QUEUE = 4096;
    /**
     * TCP copies older than this are stale backup frames: they are dropped by the writer before
     * being sent. 5 seconds in 100 microsecond ticks.
     */
    private static final long MAX_TCP_FRAME_AGE_TICKS = 5_000_000_000L / NetworkTiming.TICK_NANOS;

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
        opened.prepareWriter();
        clientSession = opened.session();
        connection = opened;
        try {
            sendViaTCP(opened, new OpenSesssionNetworkMessage(NetWorkMessageOrigin.TCP, networkId, password));
            opened.startWriter();
        } catch (IOException | RuntimeException e) {
            connection = null;
            closePhysical(opened);
            throw new RemoteDeviceError("Unable to open session on " + definition + ": " + e.getMessage(), e);
        }
        startListener(opened, currentGeneration);
    }

    @Override
    public boolean isConnected() {
        RawConnection current = connection;
        return current != null && current.isUsable();
    }

    @Override
    public void sendMidi(CustomMidiEvent event) {
        RawConnection current = connection;
        if (current == null || !current.isUsable()) {
            log.debug("Connection to {} is being restored, MIDI event dropped", definition);
            return;
        }
        long timestampTicks = current.session()
                .timestampTicks();
        long sequence = current.session()
                .getNextSequence();
        MidiNetworkMessage msg = new MidiNetworkMessage(NetWorkMessageOrigin.BOTH, networkId,
                timestampTicks, sequence, event);
        sendDual(current, msg, timestampTicks);
    }

    @Override
    public void sendClockTempo(boolean active, long tickPeriodNanos) {
        RawConnection current = connection;
        if (current == null || !current.isUsable()) {
            return;
        }
        ClockTempoNetworkMessage msg = clockTempoMessage(active, tickPeriodNanos);
        sendDual(current, msg, current.session()
                .timestampTicks());
    }

    @Override
    public void sendPong(long pingId) {
        RawConnection current = connection;
        if (current == null || !current.isUsable()) {
            return;
        }
        TcpFrameWriter writer = current.writer();
        if (writer != null) {
            writer.enqueue(pongMessage(pingId).serialize(), current.session()
                    .timestampTicks());
        }
    }

    private void sendDual(RawConnection current, NetworkMessage msg, long timestampTicks) {
        byte[] payload = msg.serialize();
        try {
            if (payload.length <= MAX_UDP_PACKET_SIZE) {
                sendViaUDP(current, payload);
            } else {
                log.debug("Frame of {} bytes exceeds UDP capacity for {}, using TCP only", payload.length, definition);
            }
        } catch (Exception e) {
            log.debug("Unable to send {} via UDP to {}: {}", msg.getType(), definition, e.getMessage());
        }
        TcpFrameWriter writer = current.writer();
        if (writer == null) {
            log.debug("TCP writer for {} is not ready, frame dropped", definition);
            return;
        }
        writer.enqueue(payload, timestampTicks);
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
                opened.prepareWriter();
                clientSession = opened.session();
                connection = opened;
                try {
                    sendViaTCP(opened, new OpenSesssionNetworkMessage(NetWorkMessageOrigin.TCP, networkId, password));
                    opened.startWriter();
                } catch (IOException | RuntimeException e) {
                    closePhysical(opened);
                    throw e;
                }
                if (!isListenerActive(currentGeneration)) {
                    closePhysical(opened);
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
        current.stopWriter();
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

    private void sendViaTCP(RawConnection current, NetworkMessage msg) throws IOException {
        synchronized (current.tcpOutputStream()) {
            OutputStream out = current.tcpOutputStream();
            msg.serialize(out);
            out.flush();
        }
    }

    private void sendViaUDP(RawConnection current, byte[] payload) throws IOException {
        if (payload.length > MAX_UDP_PACKET_SIZE) {
            return;
        }
        DatagramSocket socket = current.clientUDPSocket();
        synchronized (socket) {
            socket.send(new DatagramPacket(payload, payload.length, current.inetAddress(), transport.getPort()));
        }
    }

    /**
     * One connection and its TCP writer thread. The writer decouples TCP back-pressure from the
     * event producer and from the UDP fast path.
     */
    private final class RawConnection {
        private final NetworkClientSession session;
        private final InetAddress inetAddress;
        private final DatagramSocket clientUDPSocket;
        private final Socket clientTCPSocket;
        private final OutputStream tcpOutputStream;
        private final InputStream tcpInputStream;
        private volatile TcpFrameWriter writer;

        private RawConnection(NetworkClientSession session, InetAddress inetAddress, DatagramSocket clientUDPSocket,
                              Socket clientTCPSocket, OutputStream tcpOutputStream, InputStream tcpInputStream) {
            this.session = session;
            this.inetAddress = inetAddress;
            this.clientUDPSocket = clientUDPSocket;
            this.clientTCPSocket = clientTCPSocket;
            this.tcpOutputStream = tcpOutputStream;
            this.tcpInputStream = tcpInputStream;
        }

        private NetworkClientSession session() {
            return session;
        }

        private InetAddress inetAddress() {
            return inetAddress;
        }

        private DatagramSocket clientUDPSocket() {
            return clientUDPSocket;
        }

        private Socket clientTCPSocket() {
            return clientTCPSocket;
        }

        private OutputStream tcpOutputStream() {
            return tcpOutputStream;
        }

        private InputStream tcpInputStream() {
            return tcpInputStream;
        }

        private TcpFrameWriter writer() {
            return writer;
        }

        private void prepareWriter() {
            if (writer == null) {
                writer = new TcpFrameWriter(this);
            }
        }

        private void startWriter() {
            TcpFrameWriter current = writer;
            if (current != null) {
                current.start();
            }
        }

        private void stopWriter() {
            TcpFrameWriter current = writer;
            if (current != null) {
                current.stop();
            }
        }

        private boolean isUsable() {
            return !clientTCPSocket.isClosed();
        }
    }

    /**
     * Serializes the TCP copies and drains them on its own thread. The queue is bounded and stale
     * frames (already older than {@link #MAX_TCP_FRAME_AGE_TICKS}) are skipped: TCP is a backup
     * path, it must never accumulate an unbounded backlog.
     */
    private final class TcpFrameWriter {
        private final RawConnection connection;
        private final Object monitor = new Object();
        private final Deque<TcpFrame> queue = new ArrayDeque<>();
        private volatile boolean closed;
        private Thread thread;

        private TcpFrameWriter(RawConnection connection) {
            this.connection = connection;
        }

        private void start() {
            if (thread != null || closed) {
                return;
            }
            thread = new Thread(this::loop, "NetworkMidiOutPort-tcp-writer-" + definition);
            thread.setDaemon(true);
            thread.start();
        }

        private void enqueue(byte[] payload, long timestampTicks) {
            synchronized (monitor) {
                if (closed) {
                    return;
                }
                // Bound memory: drop the oldest queued copy when the TCP path is congested.
                if (queue.size() >= MAX_TCP_QUEUE) {
                    queue.pollFirst();
                }
                queue.addLast(new TcpFrame(payload, timestampTicks));
                monitor.notifyAll();
            }
        }

        private void stop() {
            closed = true;
            synchronized (monitor) {
                monitor.notifyAll();
            }
            Thread current = thread;
            if (current != null && current != Thread.currentThread()) {
                current.interrupt();
            }
        }

        private void loop() {
            try {
                while (!closed) {
                    TcpFrame frame;
                    synchronized (monitor) {
                        while (!closed && queue.isEmpty()) {
                            monitor.wait();
                        }
                        if (closed) {
                            return;
                        }
                        frame = queue.pollFirst();
                    }
                    long ageTicks = NetworkTiming.signedDelta(connection.session()
                            .timestampTicks(), frame.timestampTicks());
                    if (ageTicks > MAX_TCP_FRAME_AGE_TICKS) {
                        log.debug("Drop stale TCP copy for {} ({} ticks late)", definition, ageTicks);
                        continue;
                    }
                    try {
                        synchronized (connection.tcpOutputStream()) {
                            OutputStream out = connection.tcpOutputStream();
                            out.write(frame.payload());
                            out.flush();
                        }
                    } catch (IOException e) {
                        log.debug("TCP writer for {} stopped: {}", definition, e.getMessage());
                        closePhysical(connection);
                        return;
                    }
                }
            } catch (InterruptedException e) {
                Thread.currentThread()
                        .interrupt();
            }
        }
    }

    private record TcpFrame(byte[] payload, long timestampTicks) {
    }
}
