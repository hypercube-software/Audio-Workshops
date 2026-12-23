package com.hypercube.workshop.midiworkshop.api.ports.remote.client;

import com.hypercube.workshop.midiworkshop.api.CustomMidiEvent;
import com.hypercube.workshop.midiworkshop.api.errors.MidiError;
import com.hypercube.workshop.midiworkshop.api.errors.RemoteDeviceError;
import com.hypercube.workshop.midiworkshop.api.ports.local.out.MidiOutPort;
import com.hypercube.workshop.midiworkshop.api.ports.remote.NetworkIdBuilder;
import com.hypercube.workshop.midiworkshop.api.ports.remote.msg.*;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;

import javax.sound.midi.MidiMessage;
import java.io.ByteArrayOutputStream;
import java.io.Closeable;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.*;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicLong;
import java.util.regex.Pattern;

/**
 * A little experimentation to send MIDI over UDP
 */
@Slf4j
public class NetworkMidiOutPort extends MidiOutPort {
    public static final int MAX_UDP_PACKET_SIZE = 65507;
    private static final int CONNECTION_TIMEOUT_MS = 2000;
    private static final long RECONNECT_DELAY_MS = 500;
    /**
     * A full remote device definition looks like {@code host:port:deviceName}, ex: {@code hypercube.serverpit.com:10192:DS-330}
     * <p>A hardware MIDI port name is never of this shape: it has no numeric port in the middle segment.</p>
     */
    private static final Pattern REMOTE_DEVICE_PATTERN = Pattern.compile("^([^:]+):(\\d+):(\\S.*)$");
    /**
     * A partial remote device definition looks like {@code host:port}, the device name is appended later
     * <p>This avoids confusing a hardware MIDI port name containing a colon (ex: {@code debug: port 1}) with a remote endpoint.</p>
     */
    private static final Pattern REMOTE_HOST_PORT_PATTERN = Pattern.compile("^([^:]+):(\\d+)$");
    /**
     * Connection host for TCP and UDP
     */
    private final String host;
    /**
     * Connection port for TCP and UDP
     */
    private final int port;
    /**
     * Device name which is defined in the midi device library
     */
    private final String deviceName;
    /**
     * CRC32 of the deviceName
     */
    private final long networkId;
    /**
     * Something like "hypercube.serverpit.com:10192:DS-330"
     */
    private final String definition;
    /**
     * Application-wide listeners notified once a session is gracefully closed by the server.
     */
    private static final List<NetworkSessionCloseListener> gracefulCloseListeners = new CopyOnWriteArrayList<>();
    /**
     * The key of this hashmap is the "definition" string
     * <p>MidiOutNetworkDevice is multi-clients, this mean connections are shared between instances using the same definition
     */
    private final Map<String, MidiOutConnection> connections = new ConcurrentHashMap<>();
    /**
     * IP Address of the server
     */
    private volatile InetAddress inetAddress;
    /**
     * Thread waiting network messages
     */
    private volatile Thread listener;
    /**
     * Input port receiving the MIDI messages from the network
     */
    @Getter
    private volatile NetworkMidiInPort networkMidiInPort;
    /**
     * Password sent once when the session is opened. {@code null} means no password.
     */
    private volatile String password;
    /**
     * True when the port is closed explicitly. During a connection loss the port stays open
     * and the listener reconnects in the background.
     */
    private volatile boolean closing = true;
    /**
     * Set when the server sent a graceful close message: the port must not try to reconnect and
     * must not answer with another close message.
     */
    private volatile boolean closedByServer;
    /**
     * Prevents a listener from a previous connection from reconnecting after close or reopen.
     */
    private final AtomicLong sessionGeneration = new AtomicLong();

    public NetworkMidiOutPort(String definition) {
        this(definition, NetworkClientCredentials.getPassword(definition));
    }

    public NetworkMidiOutPort(String definition, String password) {
        super(definition);
        this.definition = definition;
        String[] parts = definition.split(":");
        this.host = parts[0];
        this.port = Integer.parseInt(parts[1]);
        this.deviceName = parts[2];
        this.networkId = NetworkIdBuilder.getDeviceNetworkId(deviceName);
        this.password = password;
    }

    /**
     * Change the password used by the next session opening.
     */
    public void setPassword(String password) {
        this.password = password;
    }

    public static void addGracefulCloseListener(NetworkSessionCloseListener listener) {
        if (listener != null && !gracefulCloseListeners.contains(listener)) {
            gracefulCloseListeners.add(listener);
        }
    }

    public static void removeGracefulCloseListener(NetworkSessionCloseListener listener) {
        gracefulCloseListeners.remove(listener);
    }

    private void notifyGracefulClose() {
        for (NetworkSessionCloseListener listener : gracefulCloseListeners) {
            try {
                listener.onSessionClosedByServer(definition);
            } catch (RuntimeException e) {
                log.warn("Graceful close listener failed for {}", definition, e);
            }
        }
    }

    public static boolean isRemoteAddress(String name) {
        if (name == null) {
            return false;
        }
        return REMOTE_DEVICE_PATTERN.matcher(name)
                .matches();
    }

    /**
     * Build a full remote device definition from its parts.
     *
     * @param host       server host name or IP address
     * @param port       server TCP/UDP port
     * @param deviceName name of the device in the MIDI device library
     * @return a definition like {@code host:port:deviceName}
     */
    public static String remoteDefinition(String host, int port, String deviceName) {
        return "%s:%d:%s".formatted(host, port, deviceName);
    }

    /**
     * Extract the {@code host:port} endpoint from a full remote definition.
     *
     * @param definition a definition like {@code host:port:deviceName}
     * @return the endpoint, or {@code null} when the definition is not a remote address
     */
    public static String getRemoteEndpoint(String definition) {
        if (!isRemoteAddress(definition)) {
            return null;
        }
        // The device name may contain colons, the host cannot: split only on the first two separators.
        String[] parts = definition.split(":", 3);
        return "%s:%s".formatted(parts[0], parts[1]);
    }

    /**
     * True when the given value looks like a partial remote endpoint {@code host:port} (numeric port).
     * <p>A hardware MIDI port name containing a colon (ex: {@code debug: port 1}) is NOT considered remote.</p>
     */
    public static boolean isRemoteHostPort(String name) {
        if (name == null) {
            return false;
        }
        return REMOTE_HOST_PORT_PATTERN.matcher(name)
                .matches();
    }

    @Override
    public boolean isOpen() {
        return getOpenCount() > 0;
    }

    @Override
    public void send(MidiMessage msg, long timestamp) {
        MidiOutConnection connection = connections.get(definition);
        if (connection == null) {
            if (!isOpen()) {
                throw new MidiError("Open the device before sending anything");
            }
            log.debug("Connection to {} is being restored, MIDI event dropped", name);
            return;
        }
        try {
            sendViaTCPAndUDP(connection, new MidiNetworkMessage(NetWorkMessageOrigin.BOTH, networkId, connection.session()
                    .getNextPacketId(), new CustomMidiEvent(msg)));
        } catch (RuntimeException e) {
            if (!isOpen()) {
                throw e;
            }
            log.warn("Unable to send MIDI message to {}: {}", getEndpoint(), e.getMessage());
            // Closing the socket also wakes up the listener, which then reconnects.
            discardConnection(connection);
        }
    }

    @Override
    protected void effectiveOpen() throws IOException {
        closing = false;
        closedByServer = false;
        long generation = sessionGeneration.incrementAndGet();
        MidiOutConnection connection = null;
        try {
            connection = openMidiOutConnection(false);
            connections.put(definition, connection);
            startListener(connection, generation);
            sendViaTCP(connection, new OpenSesssionNetworkMessage(NetWorkMessageOrigin.TCP, networkId, password));
        } catch (IOException | RuntimeException e) {
            closing = true;
            sessionGeneration.incrementAndGet();
            if (connection != null) {
                discardConnection(connection);
            }
            closeNetworkMidiInPort();
            interruptListener();
            throw e;
        }
    }

    @Override
    protected void effectiveClose() {
        log.info("Close network connection from {}", name);
        closing = true;
        sessionGeneration.incrementAndGet();
        MidiOutConnection connection = connections.get(definition);
        if (connection != null && !closedByServer) {
            try {
                sendViaTCP(connection, new CloseSessionNetworkMessage(NetWorkMessageOrigin.TCP, networkId));
            } catch (IOException | RuntimeException e) {
                log.debug("Unable to send close session to {}: {}", definition, e.getMessage());
            }
        }
        closeNetworkMidiInPort();
        interruptListener();
        if (connection != null) {
            discardConnection(connection);
        }
    }

    private void closeNetworkMidiInPort() {
        NetworkMidiInPort port = networkMidiInPort;
        if (port != null) {
            try {
                port.close();
            } catch (RuntimeException e) {
                log.warn("Unable to close network input for {}", definition, e);
            }
        }
    }

    private void interruptListener() {
        Thread current = listener;
        listener = null;
        if (current != null) {
            current.interrupt();
        }
    }

    private MidiOutConnection openMidiOutConnection(boolean reconnecting) throws IOException {
        DatagramSocket clientUDPSocket = null;
        Socket clientTCPSocket = null;
        InetAddress address = null;
        try {
            if (reconnecting) {
                log.debug("Open connection towards {}...", name);
            } else {
                log.info("Open connection towards {}...", name);
            }
            address = resolveHostIP();
            inetAddress = address;
            clientUDPSocket = new DatagramSocket();
            clientTCPSocket = new Socket();
            clientTCPSocket.setKeepAlive(true);
            clientTCPSocket.setTcpNoDelay(true);
            SocketAddress socketAddress = new InetSocketAddress(address, port);
            clientTCPSocket.connect(socketAddress, CONNECTION_TIMEOUT_MS);
            OutputStream tcpOutputStream = clientTCPSocket.getOutputStream();
            InputStream tcpInputStream = clientTCPSocket.getInputStream();
            NetworkClientSession session = new NetworkClientSession();
            ensureNetworkMidiInPort();
            return new MidiOutConnection(
                    session,
                    clientUDPSocket,
                    clientTCPSocket,
                    tcpOutputStream,
                    tcpInputStream);
        } catch (IOException e) {
            closeQuietly(clientTCPSocket);
            if (clientUDPSocket != null) {
                clientUDPSocket.close();
            }
            String ip = address == null ? host : address.toString();
            throw new RemoteDeviceError("Unable to connect to %s (ip: %s)".formatted(getEndpoint(), ip), e);
        }
    }

    /**
     * The network input port is kept across reconnections so its MIDI listeners and firewall
     * survive a server restart.
     */
    private void ensureNetworkMidiInPort() {
        if (networkMidiInPort == null) {
            networkMidiInPort = new NetworkMidiInPort(definition, this);
        }
        if (networkMidiInPort.getOpenCount() == 0) {
            networkMidiInPort.open();
        }
    }

    private void startListener(MidiOutConnection connection, long generation) {
        Thread thread = new Thread(() -> listenNetworkMessages(connection, generation),
                "NetworkMidiOutPort-listener-" + definition);
        thread.setDaemon(true);
        listener = thread;
        thread.start();
    }

    private boolean isListenerActive(long generation) {
        return !closing && getOpenCount() > 0 && sessionGeneration.get() == generation;
    }

    /**
     * Wait for incoming messages and push them to the {@link NetworkMidiInPort}.
     * <p>When the connection is lost (server stopped or restarted), the listener keeps the port
     * open and retries until the server accepts a new session.</p>
     */
    private void listenNetworkMessages(MidiOutConnection connection, long generation) {
        while (isListenerActive(generation)) {
            try {
                for (; ; ) {
                    NetworkMessage msg = NetworkMessage.deserialize(NetWorkMessageOrigin.TCP, connection.tcpInputStream());
                    if (msg instanceof MidiNetworkMessage midiNetworkMessage) {
                        networkMidiInPort.onNewMidiEvent(midiNetworkMessage.getEvent());
                    } else if (msg instanceof CloseSessionNetworkMessage) {
                        log.info("Network session for {} was gracefully closed by the server", definition);
                        closeFromServer();
                        return;
                    } else if (msg instanceof SessionErrorNetworkMessage sessionError) {
                        log.error("Network session rejected by '{}': {} ({})", getEndpoint(), sessionError.getType(), sessionError.getReason());
                        // The server rejected or expired the session: release this side so the next
                        // explicit open() creates a fresh connection (for instance with a new password).
                        close();
                        return;
                    } else {
                        log.warn("Unexpected network message {} from {}", msg.getType(), getEndpoint());
                        break;
                    }
                }
                if (!isListenerActive(generation)) {
                    break;
                }
                log.warn("Network connection to {} closed by server", getEndpoint());
            } catch (Exception e) {
                if (!isListenerActive(generation)) {
                    log.debug("Network listener for remote device {} stopped: {}", deviceName, e.getMessage());
                    break;
                }
                log.warn("Network connection to {} lost: {}", getEndpoint(), e.getMessage());
            }
            discardConnection(connection);
            connection = reconnect(generation);
            if (connection == null) {
                break;
            }
        }
        log.info("Network listener for remote device {} terminated", deviceName);
    }

    private void closeFromServer() {
        closedByServer = true;
        try {
            while (isOpen()) {
                close();
            }
        } finally {
            notifyGracefulClose();
        }
    }

    private MidiOutConnection reconnect(long generation) {
        int attempt = 0;
        while (isListenerActive(generation)) {
            attempt++;
            try {
                if (attempt == 1) {
                    log.info("Reconnecting to {}...", name);
                } else {
                    log.debug("Reconnecting to {} (attempt {})...", name, attempt);
                }
                MidiOutConnection connection = openMidiOutConnection(true);
                if (!isListenerActive(generation)) {
                    discardConnection(connection);
                    return null;
                }
                connections.put(definition, connection);
                try {
                    sendViaTCP(connection, new OpenSesssionNetworkMessage(NetWorkMessageOrigin.TCP, networkId, password));
                } catch (IOException | RuntimeException e) {
                    discardConnection(connection);
                    throw e;
                }
                if (!isListenerActive(generation)) {
                    discardConnection(connection);
                    return null;
                }
                log.info("Reconnected to {} (attempt {})", name, attempt);
                return connection;
            } catch (Exception e) {
                log.debug("Unable to reconnect to {} (attempt {}): {}", name, attempt, e.getMessage());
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

    private void discardConnection(MidiOutConnection connection) {
        if (connection == null) {
            return;
        }
        connections.remove(definition, connection);
        closeQuietly(connection.tcpOutputStream());
        closeQuietly(connection.tcpInputStream());
        closeQuietly(connection.clientTCPSocket());
        try {
            connection.clientUDPSocket()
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
            return InetAddress.getByName(host);
        } catch (UnknownHostException e) {
            throw new RemoteDeviceError("Unable to resolve IP for host " + host, e);
        }
    }

    /**
     * The whole idea here is sent as fast as possible MIDI messages over the network
     * <ul>
     *     <li>UDP is fast but there is no guaranty the packet will not be lost</li>
     *     <li>TCP is slow but there is a guaranty the packet will not be lost</li>
     * </ul>
     * So we send in TCP and UDP and the fastest win. The server take care of ordering and duplicate packets
     */
    private void sendViaTCPAndUDP(MidiOutConnection connection, NetworkMessage msg) {
        try {
            sendViaUDP(connection, msg);
        } catch (Exception e) {
            log.warn("Unable to send packet via UDP to {}", getEndpoint(), e);
        }
        try {
            sendViaTCP(connection, msg);
        } catch (IOException e) {
            throw new RemoteDeviceError("Unable to send packet via TCP to %s".formatted(getEndpoint()), e);
        }
    }

    private void sendViaTCP(MidiOutConnection connection, NetworkMessage msg) throws IOException {
        synchronized (connection.tcpOutputStream()) {
            var out = connection.tcpOutputStream();
            msg.serialize(out);
            out.flush();
        }
    }

    private void sendViaUDP(MidiOutConnection connection, NetworkMessage msg) throws IOException {
        try (ByteArrayOutputStream outputStream = new ByteArrayOutputStream()) {
            msg.serialize(outputStream);
            byte[] payload = outputStream.toByteArray();
            if (payload.length <= MAX_UDP_PACKET_SIZE) {
                var socket = connection.clientUDPSocket();
                synchronized (socket) {
                    socket.send(new DatagramPacket(payload, payload.length, inetAddress, port));
                }
            } else {
                log.warn("Packet size {} exceed max UDP size {}, use only TCP...", payload.length, MAX_UDP_PACKET_SIZE);
            }
        }
    }

    private String getEndpoint() {
        return "%s:%d".formatted(host, port);
    }
}
