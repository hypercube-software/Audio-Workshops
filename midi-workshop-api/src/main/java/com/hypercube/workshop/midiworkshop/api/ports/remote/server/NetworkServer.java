package com.hypercube.workshop.midiworkshop.api.ports.remote.server;

import com.hypercube.workshop.midiworkshop.api.CustomMidiEvent;
import com.hypercube.workshop.midiworkshop.api.errors.MidiError;
import com.hypercube.workshop.midiworkshop.api.listener.MidiListener;
import com.hypercube.workshop.midiworkshop.api.midi.firewall.MidiFirewallRule;
import com.hypercube.workshop.midiworkshop.api.ports.local.in.MidiInPort;
import com.hypercube.workshop.midiworkshop.api.ports.remote.msg.*;
import com.hypercube.workshop.midiworkshop.api.sysex.library.device.MidiDeviceDefinition;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.sound.midi.ShortMessage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.SocketException;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;

@Slf4j
@Service
public class NetworkServer {
    private static final int THREAD_POOL_SIZE = 10;
    @Getter
    private final NetworkServerConfig config;
    private final NetworkServerSecurity security;
    private final MidiDispatcher midiDispatcher = new MidiDispatcher(this);
    private final Object lifecycleLock = new Object();
    private final AtomicBoolean listening = new AtomicBoolean(false);
    private final List<Consumer<Boolean>> listeningListeners = new CopyOnWriteArrayList<>();
    @Getter
    private final Map<Long, NetworkServerSession> sessions = new ConcurrentHashMap<>();
    /**
     * Active physical connections. Direct TCP connections carry one session, WebSocket
     * connections can carry several sessions through the same {@link NetworkConnection}.
     */
    private final Map<NetworkConnection, ServerConnectionContext> connections = new ConcurrentHashMap<>();
    /**
     * Guards the password generation and the session map when a session is opened or expired.
     * <p>This closes the race where a password change happens between the authentication check and
     * the session registration. Password changes are rare (a reservation starts or stops), so
     * waiting for a session opening is acceptable.</p>
     */
    private final Object passwordLock = new Object();
    private volatile boolean shutdown = true;
    private volatile ExecutorService executor;
    private volatile ServerSocket tcpServerSocket;
    private volatile DatagramSocket udpServerSocket;
    private Thread tcpServerThread;
    private Thread udpServerThread;
    private Thread dispatcherThread;
    private Thread shutdownHook;
    private volatile int listenPort;
    /**
     * Optional allowlist of device names for the current session. A {@code null} value allows
     * every device of the library, an empty set allows none. The filter is configured when the
     * remote access session starts and does not change while it is running.
     */
    private volatile Set<String> allowedDevices;
    /**
     * Name of the active remote access session, sent to clients in response to
     * {@link QuerySessionNetworkMessage}. A client must present the same name to discover the
     * devices of the session.
     */
    private volatile String sessionName;
    /**
     * Optional direct SonoBus connection server endpoint ({@code host:port}) sent to clients in
     * the {@code SESSION_CONFIG} response. Empty when SonoBus is disabled, uses the public AOO
     * server, or when the server could not resolve its public endpoint.
     */
    private volatile String sonoBusPublicServer;
    /**
     * True when SonoBus traffic is tunnelled over the MPM WebSocket. Clients must then use their
     * local tunnel endpoint instead of {@link #sonoBusPublicServer}.
     */
    private volatile boolean sonoBusTunnel;

    public NetworkServer(NetworkServerConfig config, @Value("${midi.server.password:}") String password) {
        this.config = config;
        this.security = new NetworkServerSecurity(password);
    }

    /**
     * Bind the TCP and UDP ports and start the server threads.
     * <p>This method does not block: use {@link #awaitTermination()} to wait until the server stops,
     * as the command line listener does. The server can be started again after {@link #stop()}.</p>
     *
     * @param port TCP/UDP port to listen on
     * @throws MidiError when the port cannot be bound
     */
    public void start(int port) {
        synchronized (lifecycleLock) {
            if (tcpServerThread != null || udpServerThread != null || dispatcherThread != null) {
                throw new IllegalStateException("The MIDI network server is already running");
            }
            listenPort = port;
            ServerSocket tcpSocket = null;
            DatagramSocket udpSocket = null;
            try {
                tcpSocket = new ServerSocket();
                tcpSocket.setReuseAddress(true);
                tcpSocket.bind(new InetSocketAddress(port));
                listenPort = tcpSocket.getLocalPort();
                udpSocket = new DatagramSocket(null);
                udpSocket.setReuseAddress(true);
                udpSocket.bind(new InetSocketAddress(listenPort));
            } catch (IOException e) {
                if (tcpSocket != null) {
                    try {
                        tcpSocket.close();
                    } catch (IOException ignored) {
                    }
                }
                if (udpSocket != null) {
                    udpSocket.close();
                }
                throw new MidiError("Unable to start the MIDI network server on port " + port, e);
            }
            final ServerSocket boundTcpSocket = tcpSocket;
            final DatagramSocket boundUdpSocket = udpSocket;
            tcpServerSocket = boundTcpSocket;
            udpServerSocket = boundUdpSocket;
            shutdown = false;
            executor = Executors.newFixedThreadPool(4);
            dispatcherThread = new Thread(this::dispatcherThread, "NetworkServer-Dispatcher");
            dispatcherThread.setPriority(Thread.MAX_PRIORITY);
            tcpServerThread = new Thread(() -> tcpListener(boundTcpSocket), "NetworkServer-TCP");
            udpServerThread = new Thread(() -> udpListener(boundUdpSocket), "NetworkServer-UDP");
            shutdownHook = new Thread(this::stop, "NetworkServer-Shutdown");
            try {
                Runtime.getRuntime()
                        .addShutdownHook(shutdownHook);
            } catch (IllegalStateException e) {
                log.warn("Unable to register the network server shutdown hook", e);
                shutdownHook = null;
            }
            dispatcherThread.start();
            tcpServerThread.start();
            udpServerThread.start();
            setListening(true);
        }
    }

    /**
     * Wait for the server threads to terminate. Used by the command line listener to stay alive.
     */
    public void awaitTermination() {
        Thread tcpThread;
        Thread udpThread;
        Thread dispatchThread;
        synchronized (lifecycleLock) {
            tcpThread = tcpServerThread;
            udpThread = udpServerThread;
            dispatchThread = dispatcherThread;
        }
        try {
            if (udpThread != null) {
                udpThread.join();
            }
            if (tcpThread != null) {
                tcpThread.join();
            }
            if (dispatchThread != null) {
                dispatchThread.join();
            }
            log.info("MIDIUDPProxy done");
        } catch (InterruptedException e) {
            Thread.currentThread()
                    .interrupt();
            log.info("Interrupted");
            stop();
        }
    }

    /**
     * Stop listening, disconnect the sessions and release the MIDI ports opened by the server.
     * <p>This method is idempotent and can be called from any thread.</p>
     */
    public void stop() {
        Thread tcpThread;
        Thread udpThread;
        Thread dispatchThread;
        Thread hook;
        synchronized (lifecycleLock) {
            shutdown = true;
            sonoBusPublicServer = null;
            sonoBusTunnel = false;
            closeServerSockets();
            shutdownExecutor();
            disconnectAllSessions();
            tcpThread = tcpServerThread;
            udpThread = udpServerThread;
            dispatchThread = dispatcherThread;
            hook = shutdownHook;
        }
        setListening(false);
        if (hook != null && hook != Thread.currentThread()) {
            removeShutdownHook(hook);
        }
        joinThread(tcpThread);
        joinThread(udpThread);
        joinThread(dispatchThread);
        midiDispatcher.closeOpenedPorts();
        cleanupThreads(tcpThread, udpThread, dispatchThread);
    }

    /**
     * @return true when the TCP and UDP sockets are bound and the server is accepting clients
     */
    public boolean isListening() {
        return listening.get();
    }

    /**
     * Observe the server listening state.
     * <p>The listener is called immediately with the current state, then on every change.</p>
     */
    public void addListeningListener(Consumer<Boolean> listener) {
        if (listener == null) {
            return;
        }
        listeningListeners.add(listener);
        notifyListeningListener(listener, isListening());
    }

    public void removeListeningListener(Consumer<Boolean> listener) {
        listeningListeners.remove(listener);
    }

    private void setListening(boolean value) {
        boolean previous = listening.getAndSet(value);
        if (previous != value) {
            log.info("MIDI network server is {}", value ? "listening on port " + listenPort : "stopped");
            listeningListeners.forEach(listener -> notifyListeningListener(listener, value));
        }
    }

    private void notifyListeningListener(Consumer<Boolean> listener, boolean value) {
        try {
            listener.accept(value);
        } catch (RuntimeException e) {
            log.warn("Network server listening listener failed", e);
        }
    }

    private void cleanupThreads(Thread tcpThread, Thread udpThread, Thread dispatchThread) {
        Thread hookToRemove;
        synchronized (lifecycleLock) {
            if (tcpThread != null && tcpServerThread == tcpThread && (!tcpThread.isAlive() || tcpThread == Thread.currentThread())) {
                tcpServerThread = null;
            }
            if (udpThread != null && udpServerThread == udpThread && (!udpThread.isAlive() || udpThread == Thread.currentThread())) {
                udpServerThread = null;
            }
            if (dispatchThread != null && dispatcherThread == dispatchThread && (!dispatchThread.isAlive() || dispatchThread == Thread.currentThread())) {
                dispatcherThread = null;
            }
            if (tcpServerThread != null || udpServerThread != null || dispatcherThread != null) {
                return;
            }
            shutdown = true;
            closeServerSockets();
            shutdownExecutor();
            hookToRemove = shutdownHook;
            shutdownHook = null;
        }
        setListening(false);
        if (hookToRemove != null && hookToRemove != Thread.currentThread()) {
            removeShutdownHook(hookToRemove);
        }
    }

    private void removeShutdownHook(Thread hook) {
        try {
            Runtime.getRuntime()
                    .removeShutdownHook(hook);
        } catch (IllegalStateException e) {
            log.debug("JVM is already shutting down, shutdown hook not removed", e);
        }
    }

    private void joinThread(Thread thread) {
        if (thread == null || thread == Thread.currentThread()) {
            return;
        }
        try {
            thread.join(2000);
            if (thread.isAlive()) {
                log.warn("Network server thread '{}' did not stop in time", thread.getName());
            }
        } catch (InterruptedException e) {
            Thread.currentThread()
                    .interrupt();
        }
    }

    private void closeServerSockets() {
        ServerSocket tcp = tcpServerSocket;
        tcpServerSocket = null;
        if (tcp != null && !tcp.isClosed()) {
            try {
                tcp.close();
            } catch (IOException e) {
                log.debug("Unable to close the TCP server socket", e);
            }
        }
        DatagramSocket udp = udpServerSocket;
        udpServerSocket = null;
        if (udp != null && !udp.isClosed()) {
            udp.close();
        }
    }

    private void shutdownExecutor() {
        ExecutorService current = executor;
        executor = null;
        if (current != null) {
            current.shutdownNow();
        }
    }

    /**
     * Register a physical connection with the protocol engine. Transport adapters (the TCP
     * acceptor, the WebSocket endpoint) call this method once per physical connection.
     */
    public NetworkServerConnection openConnection(NetworkConnection connection) {
        if (connection == null) {
            throw new IllegalArgumentException("connection is required");
        }
        ServerConnectionContext context = new ServerConnectionContext(connection);
        connections.put(connection, context);
        return context;
    }

    private void disconnectAllSessions() {
        List<NetworkServerSession> removed = List.copyOf(sessions.values());
        sessions.clear();
        removed.forEach(session -> {
            untrack(session);
            NetworkConnection connection = session.getConnection();
            if (connection != null) {
                connection.send(new CloseSessionNetworkMessage(NetWorkMessageOrigin.TCP, session.getNetworkId()));
            }
        });
        removed.forEach(session -> {
            try {
                closeSessionResources(session);
            } catch (RuntimeException e) {
                log.error("Unable to release the resources of session {}", session.getNetworkId(), e);
            }
        });
        List<ServerConnectionContext> activeConnections = List.copyOf(connections.values());
        connections.clear();
        activeConnections.forEach(ServerConnectionContext::closeFromServer);
    }

    private void handleListenerExit() {
        boolean unexpected;
        synchronized (lifecycleLock) {
            unexpected = !shutdown;
        }
        if (unexpected) {
            log.warn("A network server listener terminated unexpectedly, stopping the server");
            stop();
        }
    }

    /**
     * Change the server password at runtime.
     * <p>This is the entry point the future administration REST API will use. Every session opened
     * with the previous password is forcefully disconnected, so a reservation slot cannot be used
     * after it expires. A blank password disables authentication.</p>
     */
    public void setPassword(String password) {
        synchronized (passwordLock) {
            long generation = security.setPassword(password);
            log.info("Network server authentication {} (password generation {})", security.isEnabled() ? "enabled" : "disabled", generation);
            List<NetworkServerSession> expired = sessions.values()
                    .stream()
                    .filter(session -> session.getAuthGeneration() != generation)
                    .toList();
            expired.forEach(session -> forceDisconnect(session, "Password changed"));
        }
    }

    public boolean isAuthenticationEnabled() {
        return security.isEnabled();
    }

    /**
     * Set the name of the active remote access session.
     */
    public void setSessionName(String sessionName) {
        this.sessionName = sessionName;
    }

    public String getSessionName() {
        return sessionName;
    }

    /**
     * Set the direct SonoBus connection server endpoint advertised to clients during session
     * discovery. A null or blank value clears it.
     */
    public void setSonoBusPublicServer(String sonoBusPublicServer) {
        this.sonoBusPublicServer = sonoBusPublicServer == null || sonoBusPublicServer.isBlank()
                ? null
                : sonoBusPublicServer.trim();
    }

    public String getSonoBusPublicServer() {
        return sonoBusPublicServer;
    }

    /**
     * Enable or disable the SonoBus-over-WebSocket tunnel advertisement sent to clients in
     * {@code SESSION_CONFIG}.
     */
    public void setSonoBusTunnel(boolean sonoBusTunnel) {
        this.sonoBusTunnel = sonoBusTunnel;
    }

    public boolean isSonoBusTunnel() {
        return sonoBusTunnel;
    }

    /**
     * @return TCP/UDP port of the server (configured port before start, bound port afterwards)
     */
    public int getPort() {
        return listenPort;
    }

    /**
     * Restrict the devices reachable during the current session.
     * <p>A {@code null} collection allows every device of the library, an empty collection
     * allows none. Sessions of devices that become disabled are disconnected immediately.</p>
     */
    public void setAllowedDevices(Collection<String> deviceNames) {
        this.allowedDevices = deviceNames == null ? null : Set.copyOf(deviceNames);
        log.info("MIDI network server device filter: {}", allowedDevices == null ? "all devices" : allowedDevices);
        if (isListening()) {
            for (NetworkServerSession session : List.copyOf(sessions.values())) {
                MidiDeviceDefinition device;
                try {
                    device = config.getDeviceByNetworkId(session.getNetworkId());
                } catch (RuntimeException e) {
                    device = null;
                }
                if (!isDeviceAllowed(device)) {
                    forceDisconnect(session, "Device discontinued");
                }
            }
        }
    }

    /**
     * @return true when {@code device} is reachable with the current device filter
     */
    public boolean isDeviceAllowed(MidiDeviceDefinition device) {
        Set<String> filter = allowedDevices;
        if (filter == null) {
            return true;
        }
        return device != null && filter.contains(device.getDeviceName());
    }

    private void onNewUDPPacket(DatagramPacket packet) {
        try (ByteArrayInputStream in = new ByteArrayInputStream(packet.getData(), packet.getOffset(), packet.getLength())) {
            NetworkMessage msg = NetworkMessage.deserialize(NetWorkMessageOrigin.UDP, in);
            if (msg instanceof MidiNetworkMessage midiMsg) {
                onNetworkMidiEvent(midiMsg);
            } else {
                // A session can only be opened over TCP: this is where the password is checked.
                log.debug("Ignoring {} message received over UDP", msg.getType());
            }
        } catch (IOException e) {
            throw new MidiError(e);
        }
    }

    private void tcpListener(ServerSocket serverSocket) {
        log.info("TCP listener started, Wait TCP clients on port {}", listenPort);
        try (ExecutorService pool = Executors.newFixedThreadPool(THREAD_POOL_SIZE)) {
            try {
                while (!shutdown && !serverSocket.isClosed()) {
                    Socket clientSocket;
                    try {
                        clientSocket = serverSocket.accept();
                    } catch (SocketException e) {
                        if (!shutdown) {
                            log.error("TCP listener error", e);
                        }
                        break;
                    }
                    pool.execute(() -> tcpThread(clientSocket));
                }
            } catch (Exception e) {
                if (!shutdown) {
                    log.error("Unexpected error in TCP listener", e);
                }
            } finally {
                pool.shutdownNow();
            }
        } finally {
            if (!serverSocket.isClosed()) {
                try {
                    serverSocket.close();
                } catch (IOException e) {
                    log.debug("Unable to close the TCP server socket", e);
                }
            }
        }
        handleListenerExit();
        log.info("TCP listener terminated");
    }

    private void tcpThread(Socket clientSocket) {
        TcpConnection connection = new TcpConnection(clientSocket);
        NetworkServerConnection handle = openConnection(connection);
        log.info("TCP Client connected: {}", String.valueOf(connection.remoteAddress()));
        try {
            var in = clientSocket.getInputStream();
            while (!shutdown) {
                try {
                    NetworkMessage msg = NetworkMessage.deserialize(NetWorkMessageOrigin.TCP, in);
                    handle.receive(msg);
                    if (msg instanceof QuerySessionNetworkMessage) {
                        break; // the session discovery connection is closed after the response
                    }
                    if (msg instanceof CloseSessionNetworkMessage || msg instanceof SessionErrorNetworkMessage) {
                        break;
                    }
                } catch (Exception e) {
                    log.error("Error processing TCP network packet from {}: {}", String.valueOf(connection.remoteAddress()), e.getMessage());
                    break;
                }
            }
        } catch (Exception e) {
            log.error("Fatal error in TCP thread {}", String.valueOf(connection.remoteAddress()), e);
        } finally {
            handle.closed();
            connection.close();
        }
        log.info("TCP thread {} terminated", String.valueOf(connection.remoteAddress()));
    }

    private void handleMessage(NetworkConnection connection, ServerConnectionContext context, NetworkMessage msg) {
        if (msg instanceof QuerySessionNetworkMessage queryMsg) {
            onQuerySession(connection, queryMsg);
        } else if (msg instanceof OpenSesssionNetworkMessage openMsg) {
            onOpenSession(connection, context, openMsg);
        } else if (msg instanceof CloseSessionNetworkMessage closeMsg) {
            onCloseSession(closeMsg.getNetworkId(), connection);
        } else if (msg instanceof MidiNetworkMessage midiMsg) {
            NetworkServerSession session = sessions.get(midiMsg.getNetworkId());
            if (session != null && session.getConnection() != connection) {
                log.warn("Drop MIDI packet for session {} from another connection", midiMsg.getHexNetworkId());
                return;
            }
            onNetworkMidiEvent(midiMsg);
        } else if (msg instanceof SessionErrorNetworkMessage) {
            log.warn("Unexpected session error message received from {}", String.valueOf(connection.remoteAddress()));
        }
    }

    private void onRealMidiEvent(NetworkServerSession session, CustomMidiEvent customMidiEvent) {
        try {
            if (customMidiEvent.getMessage()
                    .getStatus() != ShortMessage.ACTIVE_SENSING && customMidiEvent.getMessage()
                    .getStatus() != ShortMessage.TIMING_CLOCK) {
                log.info("Send back to TCP midi message from '{}': {}", session.getHardwareMidiInPort()
                        .getName(), customMidiEvent.getHexValuesSpaced());
            }
            MidiNetworkMessage msg = new MidiNetworkMessage(NetWorkMessageOrigin.TCP, session.getNetworkId(), session.getNextSentPacketCounter()
                    .incrementAndGet(), customMidiEvent);
            NetworkConnection connection = session.getConnection();
            if (connection != null) {
                connection.send(msg);
            }
        } catch (RuntimeException e) {
            log.error("Unable to serialize midi event to TCP", e);
        }
    }

    private void onNetworkMidiEvent(MidiNetworkMessage msg) {
        NetworkServerSession session = getSessions()
                .get(msg.getNetworkId());
        if (session == null) {
            log.warn("Session closed, ignore the msg");
            return;
        }
        if (session.getAuthGeneration() != security.getGeneration()) {
            // Should not happen: setPassword() already disconnected the session. This is the safety
            // net for a packet racing with the password change.
            log.warn("Session {} was opened with an old password, expire it", msg.getHexNetworkId());
            forceDisconnect(session, "Password changed");
            return;
        }

        MidiDeviceDefinition device = config.getDeviceByNetworkId(msg.getNetworkId());
        if (device == null) {
            log.warn("Unknown device for network session {}", msg.getHexNetworkId());
            forceDisconnect(session, "Unknown device");
            return;
        }
        if (!isDeviceAllowed(device)) {
            log.warn("Device '{}' is disabled for session {}", device.getDeviceName(), msg.getHexNetworkId());
            forceDisconnect(session, "Device disabled for this session");
            return;
        }
        byte[] data = msg.getEvent()
                .getMessage()
                .getMessage();
        Optional<MidiFirewallRule> blocked = device.getFirewall()
                .match(data);
        if (blocked.isPresent()) {
            log.warn("MIDI firewall blocked '{}' from session {} for device '{}' (rule: {})",
                    msg.getEvent()
                            .getHexValuesSpaced(),
                    msg.getHexNetworkId(),
                    device.getDeviceName(),
                    blocked.get()
                            .getName());
            return;
        }
        log.info("Receive {} bytes , packet {}, networkId {} => {}",
                msg.getEvent()
                        .getMessage()
                        .getLength(),
                msg.getPacketId(),
                msg.getHexNetworkId(),
                device.getDeviceName());
        session.addNewPacket(msg.getOrigin(), msg.getPacketId(), data);
    }

    /**
     * Close the session only when it still belongs to this connection.
     * <p>This prevents an old connection from removing a newer session that reused the same
     * network id.</p>
     */
    private void onCloseSession(long networkId, NetworkConnection connection) {
        log.info("close session %08X".formatted(networkId));
        NetworkServerSession session = getSessions().get(networkId);
        if (session != null && session.getConnection() == connection) {
            if (getSessions().remove(networkId, session)) {
                untrack(session);
                closeSessionResources(session);
            }
        }
    }

    /**
     * Expire a session after a password change. The client is notified, then the connection is
     * closed once it no longer carries any session.
     */
    private void forceDisconnect(NetworkServerSession session, String reason) {
        if (!getSessions().remove(session.getNetworkId(), session)) {
            return;
        }
        log.info("Expire network session {}: {}", session.getNetworkId(), reason);
        untrack(session);
        NetworkConnection connection = session.getConnection();
        if (connection != null) {
            connection.send(new SessionErrorNetworkMessage(NetWorkMessageOrigin.TCP, session.getNetworkId(),
                    NetworkMessageType.SESSION_EXPIRED, reason));
        }
        closeSessionResources(session);
        if (connection != null) {
            closeConnectionIfUnused(connection);
        }
    }

    private static void closeSessionResources(NetworkServerSession session) {
        synchronized (session) {
            var inputMidiPort = session.getHardwareMidiInPort();
            if (inputMidiPort != null) {
                if (session.getHardwareMidiListener() != null) {
                    inputMidiPort.removeListener(session.getHardwareMidiListener());
                }
                try {
                    inputMidiPort.close();
                } catch (Exception e) {
                    log.error("Unable to close device '{}'", inputMidiPort.getName(), e);
                }
                session.setHardwareMidiInPort(null);
                session.setHardwareMidiListener(null);
            }
        }
    }

    /**
     * Answer a {@link QuerySessionNetworkMessage} without opening a MIDI session: authenticate
     * the client, check that the session name matches the active one, then return the effective
     * list of devices (all library devices or the granted subset).
     */
    private void onQuerySession(NetworkConnection connection, QuerySessionNetworkMessage query) {
        SessionConfigNetworkMessage response;
        synchronized (passwordLock) {
            if (query.getVersion() > SessionConfigNetworkMessage.PROTOCOL_VERSION) {
                response = SessionConfigNetworkMessage.error(SessionConfigStatus.UNSUPPORTED_VERSION,
                        query.getSessionName(), "Unsupported protocol version " + query.getVersion());
            } else if (!security.authenticate(query.getPassword())) {
                log.warn("Rejected session query from {}: invalid password", String.valueOf(connection.remoteAddress()));
                response = SessionConfigNetworkMessage.error(SessionConfigStatus.AUTHENTICATION_FAILED,
                        query.getSessionName(), "Invalid password");
            } else {
                String activeSessionName = sessionName;
                if (activeSessionName == null || activeSessionName.isBlank()) {
                    response = SessionConfigNetworkMessage.error(SessionConfigStatus.SESSION_NOT_ACTIVE,
                            null, "No remote access session is active");
                } else if (query.getSessionName() == null || !activeSessionName.equals(query.getSessionName()
                        .trim())) {
                    log.warn("Rejected session query from {}: session name '{}' does not match '{}'",
                            String.valueOf(connection.remoteAddress()), query.getSessionName(), activeSessionName);
                    response = SessionConfigNetworkMessage.error(SessionConfigStatus.SESSION_MISMATCH,
                            activeSessionName, "Unknown session name");
                } else {
                    List<String> devices = effectiveDeviceNames();
                    log.info("Session query from {} accepted: {} device(s) granted", String.valueOf(connection.remoteAddress()), devices.size());
                    response = SessionConfigNetworkMessage.ok(activeSessionName, devices, sonoBusPublicServer, sonoBusTunnel);
                }
            }
        }
        connection.send(response);
    }

    private List<String> effectiveDeviceNames() {
        Set<String> filter = allowedDevices;
        if (filter != null) {
            return filter.stream()
                    .sorted()
                    .toList();
        }
        if (config == null || config.midiDeviceLibrary() == null) {
            return List.of();
        }
        Map<String, MidiDeviceDefinition> devices = config.midiDeviceLibrary()
                .getDevices();
        if (devices == null) {
            return List.of();
        }
        return devices.values()
                .stream()
                .filter(java.util.Objects::nonNull)
                .map(MidiDeviceDefinition::getDeviceName)
                .filter(name -> name != null && !name.isBlank())
                .sorted()
                .toList();
    }

    private boolean onOpenSession(NetworkConnection connection, ServerConnectionContext context, OpenSesssionNetworkMessage msg) {
        synchronized (passwordLock) {
            if (!security.authenticate(msg.getPassword())) {
                log.warn("Rejected network session {} from {}: invalid password", msg.getHexNetworkId(), String.valueOf(connection.remoteAddress()));
                connection.send(new SessionErrorNetworkMessage(NetWorkMessageOrigin.TCP, msg.getNetworkId(),
                        NetworkMessageType.AUTHENTICATION_FAILED, "Invalid password"));
                return false;
            }

            // clean up existing session if any
            NetworkServerSession previous = getSessions().remove(msg.getNetworkId());
            if (previous != null) {
                log.info("Clean up existing session for {}", msg.getHexNetworkId());
                untrack(previous);
                NetworkConnection previousConnection = previous.getConnection();
                if (previousConnection != null && previousConnection != connection) {
                    previousConnection.send(new SessionErrorNetworkMessage(NetWorkMessageOrigin.TCP, previous.getNetworkId(),
                            NetworkMessageType.SESSION_EXPIRED, "Session replaced"));
                }
                closeSessionResources(previous);
                if (previousConnection != null && previousConnection != connection) {
                    closeConnectionIfUnused(previousConnection);
                }
            }

            MidiDeviceDefinition device = config.getDeviceByNetworkId(msg.getNetworkId());
            if (device == null) {
                log.warn("Rejected network session {} from {}: unknown device", msg.getHexNetworkId(), String.valueOf(connection.remoteAddress()));
                connection.send(new SessionErrorNetworkMessage(NetWorkMessageOrigin.TCP, msg.getNetworkId(),
                        NetworkMessageType.SESSION_EXPIRED, "Unknown device"));
                return false;
            }
            if (!isDeviceAllowed(device)) {
                log.warn("Rejected network session {} from {}: device '{}' is disabled for this session", msg.getHexNetworkId(),
                        String.valueOf(connection.remoteAddress()), device.getDeviceName());
                connection.send(new SessionErrorNetworkMessage(NetWorkMessageOrigin.TCP, msg.getNetworkId(),
                        NetworkMessageType.SESSION_EXPIRED, "Device disabled for this session"));
                return false;
            }
            MidiInPort inputPort = resolveInputPort(device);
            NetworkServerSession session = new NetworkServerSession(connection, msg.getNetworkId(), null, security.getGeneration());
            getSessions()
                    .put(msg.getNetworkId(), session);
            context.openedNetworkIds.add(msg.getNetworkId());
            try {
                log.info("open session {}", msg.getHexNetworkId());
                bindSessionInputPort(session, inputPort);
            } catch (RuntimeException e) {
                getSessions().remove(msg.getNetworkId(), session);
                context.openedNetworkIds.remove(msg.getNetworkId());
                closeSessionResources(session);
                throw e;
            }
            return true;
        }
    }

    private void untrack(NetworkServerSession session) {
        NetworkConnection connection = session.getConnection();
        if (connection == null) {
            return;
        }
        ServerConnectionContext context = connections.get(connection);
        if (context != null) {
            context.openedNetworkIds.remove(session.getNetworkId());
        }
    }

    private void closeConnectionIfUnused(NetworkConnection connection) {
        ServerConnectionContext context = connections.get(connection);
        if (context != null && context.openedNetworkIds.isEmpty()) {
            context.closeFromServer();
        }
    }

    /**
     * Rebind the active sessions to the current device ports. Called after a MIDI port scan or a
     * device library edit so a device that just became available can be used by remote clients,
     * and so existing sessions do not keep stale port instances.
     */
    public void refreshSessions() {
        if (!isListening()) {
            return;
        }
        log.info("Refresh MIDI network sessions...");
        for (NetworkServerSession session : List.copyOf(sessions.values())) {
            MidiDeviceDefinition device;
            try {
                device = config.getDeviceByNetworkId(session.getNetworkId());
            } catch (RuntimeException e) {
                log.warn("Device of network session {} is no longer available: {}", "%08X".formatted(session.getNetworkId()), e.getMessage());
                forceDisconnect(session, "Device not available");
                continue;
            }
            if (!isDeviceAllowed(device)) {
                forceDisconnect(session, "Device disabled for this session");
                continue;
            }
            try {
                bindSessionInputPort(session, resolveInputPort(device));
            } catch (RuntimeException e) {
                log.error("Unable to refresh MIDI network session {} for device '{}'",
                        "%08X".formatted(session.getNetworkId()), device.getDeviceName(), e);
            }
        }
        log.info("MIDI network sessions refreshed.");
    }

    private MidiInPort resolveInputPort(MidiDeviceDefinition device) {
        MidiInPort inputPort = config
                .midiPortsManager()
                .getInput(device.getInputMidiDevice())
                .orElse(null);
        if (inputPort == null) {
            inputPort = config
                    .midiPortsManager()
                    .getInput("debug")
                    .orElse(null);
        }
        return inputPort;
    }

    private void bindSessionInputPort(NetworkServerSession session, MidiInPort inputPort) {
        synchronized (session) {
            MidiInPort currentPort = session.getHardwareMidiInPort();
            MidiListener currentListener = session.getHardwareMidiListener();
            if (currentPort == inputPort && (inputPort == null || (currentListener != null && inputPort.isOpen()))) {
                return;
            }
            if (currentPort != null) {
                if (currentListener != null) {
                    currentPort.removeListener(currentListener);
                }
                if (currentPort != inputPort || currentListener != null) {
                    try {
                        currentPort.close();
                    } catch (RuntimeException e) {
                        log.error("Unable to close device '{}'", currentPort.getName(), e);
                    }
                }
                session.setHardwareMidiInPort(null);
                session.setHardwareMidiListener(null);
            }
            if (inputPort == null) {
                log.warn("No Midi input port found for session {}", "%08X".formatted(session.getNetworkId()));
                return;
            }
            boolean opened = false;
            try {
                log.info("Listening Midi port {}", inputPort.getName());
                inputPort.open();
                opened = true;
                MidiListener listener = (midiInDevice, event) -> onRealMidiEvent(session, event);
                inputPort.addListener(listener);
                session.setHardwareMidiInPort(inputPort);
                session.setHardwareMidiListener(listener);
            } catch (RuntimeException e) {
                if (opened) {
                    try {
                        inputPort.close();
                    } catch (RuntimeException closeError) {
                        log.error("Unable to close device '{}'", inputPort.getName(), closeError);
                    }
                }
                throw e;
            }
        }
    }

    private void udpListener(DatagramSocket serverSocket) {
        log.info("UDP Listener started, Wait UDP clients on port {}", listenPort);
        try (serverSocket) {
            byte[] receiveData = new byte[65507];
            DatagramPacket receivePacket = new DatagramPacket(receiveData, receiveData.length);
            while (!shutdown && !serverSocket.isClosed()) {
                serverSocket.receive(receivePacket);
                ExecutorService currentExecutor = executor;
                if (currentExecutor != null && !currentExecutor.isShutdown()) {
                    try {
                        currentExecutor.execute(() -> onNewUDPPacket(receivePacket));
                    } catch (RejectedExecutionException e) {
                        if (!shutdown) {
                            log.warn("UDP packet rejected", e);
                        }
                    }
                }
            }
        } catch (SocketException e) {
            if (!shutdown) {
                log.error("Unexpected error in UDP listener", e);
            }
        } catch (Exception e) {
            if (!shutdown) {
                log.error("Unexpected error in UDP listener", e);
            }
        }
        handleListenerExit();
        log.info("UDP Listener terminated");
    }

    private void dispatcherThread() {
        log.info("DispatcherThread started, waiting ordered queued MIDI events...");
        try {
            while (!shutdown) {
                boolean packetProcessed = false;
                for (NetworkServerSession s : sessions.values()) {
                    packetProcessed |= s.takePacket()
                            .map(p -> {
                                midiDispatcher.onNewNetworkPacket(p);
                                return true;
                            })
                            .orElse(false);
                }
                // prevent active loop if no packet is processed
                if (!packetProcessed) {
                    try {
                        Thread.sleep(1);
                    } catch (InterruptedException e) {
                        Thread.currentThread()
                                .interrupt();
                        break;
                    }
                }
            }
        } catch (RuntimeException e) {
            if (!shutdown) {
                log.error("Unexpected error in dispatcher", e);
            }
        } finally {
            log.info("DispatcherThread terminated");
        }
        handleListenerExit();
    }

    /**
     * Protocol context bound to one physical connection. It tracks the sessions opened on that
     * connection so a single WebSocket can carry several devices and close only its own sessions.
     */
    private final class ServerConnectionContext implements NetworkServerConnection {
        private final NetworkConnection connection;
        private final Set<Long> openedNetworkIds = ConcurrentHashMap.newKeySet();
        private final AtomicBoolean closed = new AtomicBoolean(false);

        private ServerConnectionContext(NetworkConnection connection) {
            this.connection = connection;
        }

        @Override
        public void receive(NetworkMessage message) {
            if (closed.get()) {
                return;
            }
            try {
                handleMessage(connection, this, message);
            } catch (RuntimeException e) {
                log.error("Error processing network message {} from {}", message.getType(), String.valueOf(connection.remoteAddress()), e);
            }
        }

        @Override
        public void closed() {
            if (!closed.compareAndSet(false, true)) {
                return;
            }
            connections.remove(connection, this);
            for (Long networkId : List.copyOf(openedNetworkIds)) {
                NetworkServerSession session = sessions.get(networkId);
                if (session != null && session.getConnection() == connection && sessions.remove(networkId, session)) {
                    closeSessionResources(session);
                }
            }
            openedNetworkIds.clear();
        }

        private void closeFromServer() {
            closed.set(true);
            connections.remove(connection, this);
            connection.close();
        }
    }
}
