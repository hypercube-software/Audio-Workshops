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
import java.util.concurrent.ScheduledExecutorService;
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
    private final List<PlayoutDelayListener> playoutDelayListeners = new CopyOnWriteArrayList<>();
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
    private Thread shutdownHook;
    private volatile int listenPort;
    private volatile NetworkEventScheduler eventScheduler;
    private static final int MAX_PENDING_EVENTS_DURING_PROBE = 8192;
    private final Map<NetworkServerSession, ServerMidiClock> sessionClocks = new ConcurrentHashMap<>();
    private final Map<NetworkServerSession, PlayoutDelayProbe> delayProbes = new ConcurrentHashMap<>();
    private final Map<NetworkServerSession, List<PendingEvent>> pendingEventsDuringProbe = new ConcurrentHashMap<>();
    private final Object probeLock = new Object();
    private volatile ScheduledExecutorService pingScheduler;
    /**
     * Default playout delay applied to incoming MIDI events: network jitter is absorbed by
     * delaying every event by this fixed amount on the server clock.
     */
    public static final long AUTO_PLAYOUT_DELAY_MS = -1L;
    public static final long DEFAULT_FALLBACK_PLAYOUT_DELAY_MS = 100L;
    public static final long DEFAULT_PLAYOUT_DELAY_MS = DEFAULT_FALLBACK_PLAYOUT_DELAY_MS;
    public static final long DEFAULT_MAX_LATENESS_MS = 500L;
    private volatile boolean autoPlayoutDelay = true;
    private volatile long playoutDelayNanos = DEFAULT_FALLBACK_PLAYOUT_DELAY_MS * 1_000_000L;
    private volatile long maxLatenessNanos = DEFAULT_MAX_LATENESS_MS * 1_000_000L;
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
     * the {@code SESSION_CONFIG} response when {@link #sonoBusMode} is
     * {@link SonoBusMode#DIRECT}.
     */
    private volatile String sonoBusPublicServer;
    /**
     * How clients must connect SonoBus for the active session.
     */
    private volatile SonoBusMode sonoBusMode = SonoBusMode.DISABLED;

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
            if (tcpServerThread != null || udpServerThread != null || eventScheduler != null) {
                throw new IllegalStateException("The MIDI network server is already running");
            }
            listenPort = port;
            ServerSocket tcpSocket = null;
            DatagramSocket udpSocket = null;
            int attempts = port == 0 ? 20 : 1;
            IOException bindError = null;
            for (int attempt = 0; attempt < attempts; attempt++) {
                try {
                    // Bind the UDP socket first when an ephemeral port is requested: the OS then
                    // chooses a port outside its UDP-excluded ranges; the TCP socket reuses it.
                    udpSocket = new DatagramSocket(null);
                    udpSocket.setReuseAddress(true);
                    udpSocket.bind(new InetSocketAddress(port));
                    listenPort = port == 0 ? udpSocket.getLocalPort() : port;
                    tcpSocket = new ServerSocket();
                    tcpSocket.setReuseAddress(true);
                    tcpSocket.bind(new InetSocketAddress(listenPort));
                    bindError = null;
                    break;
                } catch (IOException e) {
                    bindError = e;
                    if (tcpSocket != null) {
                        try {
                            tcpSocket.close();
                        } catch (IOException ignored) {
                        }
                        tcpSocket = null;
                    }
                    if (udpSocket != null) {
                        udpSocket.close();
                        udpSocket = null;
                    }
                    if (port != 0) {
                        break;
                    }
                }
            }
            if (tcpSocket == null || udpSocket == null) {
                throw new MidiError("Unable to start the MIDI network server on port " + port,
                        bindError == null ? new IOException("Could not bind TCP and UDP sockets") : bindError);
            }
            final ServerSocket boundTcpSocket = tcpSocket;
            final DatagramSocket boundUdpSocket = udpSocket;
            tcpServerSocket = boundTcpSocket;
            udpServerSocket = boundUdpSocket;
            shutdown = false;
            executor = Executors.newFixedThreadPool(4);
            pingScheduler = Executors.newSingleThreadScheduledExecutor(runnable -> {
                Thread thread = new Thread(runnable, "NetworkServer-PingProbe");
                thread.setDaemon(true);
                return thread;
            });
            NetworkEventScheduler scheduler = new NetworkEventScheduler(this::dispatchScheduledPacket);
            eventScheduler = scheduler;
            scheduler.start();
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
        synchronized (lifecycleLock) {
            tcpThread = tcpServerThread;
            udpThread = udpServerThread;
        }
        try {
            if (udpThread != null) {
                udpThread.join();
            }
            if (tcpThread != null) {
                tcpThread.join();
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
        Thread hook;
        NetworkEventScheduler scheduler;
        synchronized (lifecycleLock) {
            shutdown = true;
            sonoBusPublicServer = null;
            sonoBusMode = SonoBusMode.DISABLED;
            closeServerSockets();
            shutdownExecutor();
            disconnectAllSessions();
            ScheduledExecutorService ping = pingScheduler;
            pingScheduler = null;
            if (ping != null) {
                ping.shutdownNow();
            }
            scheduler = eventScheduler;
            eventScheduler = null;
            tcpThread = tcpServerThread;
            udpThread = udpServerThread;
            hook = shutdownHook;
        }
        if (scheduler != null) {
            scheduler.close();
        }
        setListening(false);
        if (hook != null && hook != Thread.currentThread()) {
            removeShutdownHook(hook);
        }
        joinThread(tcpThread);
        joinThread(udpThread);
        midiDispatcher.closeOpenedPorts();
        cleanupThreads(tcpThread, udpThread);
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

    /**
     * Observe the automatic playout delay measured for each network session and its removal
     * when the session ends.
     */
    public void addPlayoutDelayListener(PlayoutDelayListener listener) {
        if (listener == null) {
            return;
        }
        playoutDelayListeners.add(listener);
    }

    public void removePlayoutDelayListener(PlayoutDelayListener listener) {
        playoutDelayListeners.remove(listener);
    }

    private void notifyPlayoutDelayMeasured(long networkId, long delayMs) {
        for (PlayoutDelayListener listener : playoutDelayListeners) {
            try {
                listener.onPlayoutDelayMeasured(networkId, delayMs);
            } catch (RuntimeException e) {
                log.warn("Network server playout delay listener failed", e);
            }
        }
    }

    private void notifySessionClosed(long networkId) {
        for (PlayoutDelayListener listener : playoutDelayListeners) {
            try {
                listener.onSessionClosed(networkId);
            } catch (RuntimeException e) {
                log.warn("Network server playout delay listener failed", e);
            }
        }
    }

    private void sendPlayoutDelay(NetworkServerSession session, long delayMs) {
        NetworkConnection connection = session.getConnection();
        if (connection == null) {
            return;
        }
        try {
            connection.send(new PlayoutDelayNetworkMessage(NetWorkMessageOrigin.TCP, session.getNetworkId(), delayMs));
        } catch (RuntimeException e) {
            log.warn("Unable to send playout delay for session {}", "%08X".formatted(session.getNetworkId()), e);
        }
    }

    private void cleanupThreads(Thread tcpThread, Thread udpThread) {
        Thread hookToRemove;
        synchronized (lifecycleLock) {
            if (tcpThread != null && tcpServerThread == tcpThread && (!tcpThread.isAlive() || tcpThread == Thread.currentThread())) {
                tcpServerThread = null;
            }
            if (udpThread != null && udpServerThread == udpThread && (!udpThread.isAlive() || udpThread == Thread.currentThread())) {
                udpServerThread = null;
            }
            if (tcpServerThread != null || udpServerThread != null) {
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
     * Set the SonoBus connection mode advertised to clients in {@code SESSION_CONFIG}.
     */
    public void setSonoBusMode(SonoBusMode sonoBusMode) {
        this.sonoBusMode = sonoBusMode == null ? SonoBusMode.DISABLED : sonoBusMode;
    }

    public SonoBusMode getSonoBusMode() {
        return sonoBusMode;
    }

    /**
     * @return TCP/UDP port of the server (configured port before start, bound port afterwards)
     */
    public int getPort() {
        return listenPort;
    }

    /**
     * Set the fixed delay used to absorb network jitter before events are played on the device.
     * A low value favors live playing; a higher value gives a sequencer more room to receive
     * UDP-lost events through the TCP copy.
     */
    public void setPlayoutDelayMs(long delayMs) {
        if (delayMs < 0) {
            this.autoPlayoutDelay = true;
            this.playoutDelayNanos = DEFAULT_FALLBACK_PLAYOUT_DELAY_MS * 1_000_000L;
        } else {
            this.autoPlayoutDelay = false;
            this.playoutDelayNanos = delayMs * 1_000_000L;
        }
    }

    /**
     * @return the fixed playout delay in milliseconds, or {@link #AUTO_PLAYOUT_DELAY_MS} when the
     *         server chooses it automatically from the Ping/Pong probe
     */
    public long getPlayoutDelayMs() {
        return autoPlayoutDelay ? AUTO_PLAYOUT_DELAY_MS : playoutDelayNanos / 1_000_000L;
    }

    public boolean isAutoPlayoutDelay() {
        return autoPlayoutDelay;
    }

    /**
     * Maximum lateness accepted for an event before it is discarded (note-offs are always
     * forwarded to avoid stuck notes).
     */
    public void setMaxLatenessMs(long latenessMs) {
        this.maxLatenessNanos = Math.max(0L, latenessMs) * 1_000_000L;
    }

    public long getMaxLatenessMs() {
        return maxLatenessNanos / 1_000_000L;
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
            } else if (msg instanceof ClockTempoNetworkMessage clockMsg) {
                onClockTempo(clockMsg);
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
        } else if (msg instanceof ClockTempoNetworkMessage clockMsg) {
            NetworkServerSession session = sessions.get(clockMsg.getNetworkId());
            if (session != null && session.getConnection() != connection) {
                log.warn("Drop clock tempo for session {} from another connection", clockMsg.getHexNetworkId());
                return;
            }
            onClockTempo(clockMsg);
        } else if (msg instanceof PongNetworkMessage pongMsg) {
            NetworkServerSession session = sessions.get(pongMsg.getNetworkId());
            if (session != null && session.getConnection() == connection) {
                PlayoutDelayProbe probe = delayProbes.get(session);
                if (probe != null) {
                    probe.onPong(pongMsg.getPingId(), System.nanoTime());
                }
            }
        } else if (msg instanceof SessionErrorNetworkMessage) {
            log.warn("Unexpected session error message received from {}", String.valueOf(connection.remoteAddress()));
        }
    }

    private void onRealMidiEvent(NetworkServerSession session, CustomMidiEvent customMidiEvent) {
        try {
            int status = customMidiEvent.getMessage()
                    .getStatus();
            // Never echo clock/active-sensing back to the client: the client regenerates the
            // clock and an echoed F8 would be measured as a second, faster clock source.
            if (status == ShortMessage.ACTIVE_SENSING || status == ShortMessage.TIMING_CLOCK) {
                return;
            }
            log.debug("Send back to TCP midi message from '{}': {}", session.getHardwareMidiInPort()
                    .getName(), customMidiEvent.getHexValuesSpaced());
            MidiNetworkMessage msg = new MidiNetworkMessage(NetWorkMessageOrigin.TCP, session.getNetworkId(),
                    0L, session.getNextSentSequence(), customMidiEvent);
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
        long nowNanos = System.nanoTime();
        if (autoPlayoutDelay) {
            synchronized (probeLock) {
                // The automatic playout delay must be measured before the session timeline is
                // anchored: hold events received during the short Ping/Pong probe and replay
                // them together once the delay is known.
                if (!session.isAnchored() && delayProbes.containsKey(session)) {
                    List<PendingEvent> pending = pendingEventsDuringProbe.computeIfAbsent(session,
                            ignored -> new java.util.ArrayList<>());
                    if (pending.size() < MAX_PENDING_EVENTS_DURING_PROBE) {
                        pending.add(new PendingEvent(msg.getOrigin(), msg.getTimestampTicks(), msg.getSequence(), data));
                    } else {
                        log.debug("Pre-probe event queue full for session {}, dropping sequence {}",
                                msg.getHexNetworkId(), msg.getSequence());
                    }
                    return;
                }
            }
        }
        scheduleAcceptedEvent(session, msg.getOrigin(), msg.getTimestampTicks(), msg.getSequence(), data, nowNanos, device);
    }

    private void scheduleAcceptedEvent(NetworkServerSession session, NetWorkMessageOrigin origin,
                                       long timestampTicks, long sequence, byte[] data, long nowNanos,
                                       MidiDeviceDefinition device) {
        long delayNanos = autoPlayoutDelay
                ? session.effectivePlayoutDelayNanos(playoutDelayNanos)
                : playoutDelayNanos;
        Optional<NetworkPacket> accepted = session.acceptMidiPacket(origin, timestampTicks,
                sequence, data, nowNanos, delayNanos, maxLatenessNanos);
        if (accepted.isEmpty()) {
            return;
        }
        log.debug("Receive {} bytes, sequence {}, networkId {} => {}", data.length, sequence,
                "%08X".formatted(session.getNetworkId()), device == null ? "?" : device.getDeviceName());
        NetworkEventScheduler scheduler = eventScheduler;
        if (scheduler != null) {
            scheduler.schedule(accepted.get());
        }
    }

    private record PendingEvent(NetWorkMessageOrigin origin, long timestampTicks, long sequence, byte[] data) {
    }

    private void onClockTempo(ClockTempoNetworkMessage msg) {
        NetworkServerSession session = getSessions().get(msg.getNetworkId());
        if (session == null) {
            return;
        }
        if (session.getAuthGeneration() != security.getGeneration()) {
            forceDisconnect(session, "Password changed");
            return;
        }
        if (!session.acceptClockState(msg.getClockSequence(), msg.isActive(), msg.getTickPeriodNanos())) {
            log.debug("Ignore stale clock tempo {} for session {}", msg.getClockSequence(), msg.getHexNetworkId());
            return;
        }
        applyClockState(session);
    }

    /**
     * Start/update/stop the local clock generator from the state stored on the session.
     */
    private void applyClockState(NetworkServerSession session) {
        boolean active = session.isClockActive();
        long period = session.getLastClockTempoNanos();
        if (!active && !sessionClocks.containsKey(session)) {
            return;
        }
        ServerMidiClock clock = sessionClocks.computeIfAbsent(session, s ->
                new ServerMidiClock("%08X".formatted(s.getNetworkId()), () -> midiDispatcher.sendClock(s)));
        clock.applyState(active, period);
    }

    private void stopSessionClock(NetworkServerSession session) {
        ServerMidiClock clock = sessionClocks.remove(session);
        if (clock != null) {
            clock.close();
        }
    }

    private void dispatchScheduledPacket(NetworkPacket packet) {
        NetworkServerSession session = packet.session();
        if (session == null || getSessions().get(session.getNetworkId()) != session) {
            return;
        }
        session.markDispatched(packet.targetNanos(), packet.sequence());
        midiDispatcher.onNewNetworkPacket(packet);
        if (isTransportStart(packet.payload()) && session.hasKnownClockTempo() && !session.isClockActive()) {
            // A transport Start/Continue received after a clock silence restarts the local clock
            // at the last known tempo, even if the dedicated clock message did not arrive.
            session.activateLastClockTempo();
            applyClockState(session);
        }
    }

    private static boolean isTransportStart(byte[] payload) {
        if (payload == null || payload.length < 1) {
            return false;
        }
        int status = payload[0] & 0xFF;
        return status == ShortMessage.START || status == ShortMessage.CONTINUE;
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

    private void startDelayProbe(NetworkServerSession session, NetworkConnection connection) {
        ScheduledExecutorService scheduler = pingScheduler;
        if (!autoPlayoutDelay || scheduler == null) {
            return;
        }
        PlayoutDelayProbe probe = new PlayoutDelayProbe(session.getNetworkId(), connection::send,
                delayMs -> finishDelayProbe(session, delayMs), scheduler);
        delayProbes.put(session, probe);
        probe.start();
    }

    private void finishDelayProbe(NetworkServerSession session, long delayMs) {
        List<PendingEvent> pending = null;
        MidiDeviceDefinition device = null;
        synchronized (probeLock) {
            delayProbes.remove(session);
            if (getSessions().get(session.getNetworkId()) != session) {
                pendingEventsDuringProbe.remove(session);
                return;
            }
            session.setAutoPlayoutDelayNanos(delayMs * 1_000_000L);
            log.info("Automatic MIDI playout delay for session %08X: {} ms".formatted(session.getNetworkId()), delayMs);
            notifyPlayoutDelayMeasured(session.getNetworkId(), delayMs);
            sendPlayoutDelay(session, delayMs);
            pending = pendingEventsDuringProbe.remove(session);
            if (pending != null && !pending.isEmpty()) {
                try {
                    device = config.getDeviceByNetworkId(session.getNetworkId());
                } catch (RuntimeException e) {
                    device = null;
                }
                long nowNanos = System.nanoTime();
                pending.sort(java.util.Comparator.comparingLong(PendingEvent::timestampTicks)
                        .thenComparingLong(PendingEvent::sequence));
                for (PendingEvent event : pending) {
                    scheduleAcceptedEvent(session, event.origin(), event.timestampTicks(), event.sequence(),
                            event.data(), nowNanos, device);
                }
            }
        }
    }

    private void stopDelayProbe(NetworkServerSession session) {
        synchronized (probeLock) {
            pendingEventsDuringProbe.remove(session);
            PlayoutDelayProbe probe = delayProbes.remove(session);
            if (probe != null) {
                probe.cancel();
            }
        }
    }

    private void closeSessionResources(NetworkServerSession session) {
        notifySessionClosed(session.getNetworkId());
        stopDelayProbe(session);
        stopSessionClock(session);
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
                    response = SessionConfigNetworkMessage.ok(activeSessionName, devices, sonoBusPublicServer, sonoBusMode);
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
            if (autoPlayoutDelay) {
                startDelayProbe(session, connection);
            } else {
                sendPlayoutDelay(session, playoutDelayNanos / 1_000_000L);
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
                // Copy the datagram before handing it to a worker: the receive buffer is reused
                // by the next packet and UDP workers run concurrently.
                byte[] payload = java.util.Arrays.copyOfRange(receivePacket.getData(), receivePacket.getOffset(),
                        receivePacket.getOffset() + receivePacket.getLength());
                DatagramPacket copy = new DatagramPacket(payload, payload.length);
                ExecutorService currentExecutor = executor;
                if (currentExecutor != null && !currentExecutor.isShutdown()) {
                    try {
                        currentExecutor.execute(() -> onNewUDPPacket(copy));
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
