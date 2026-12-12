package com.hypercube.workshop.midiworkshop.api.ports.remote.server;

import com.hypercube.workshop.midiworkshop.api.CustomMidiEvent;
import com.hypercube.workshop.midiworkshop.api.errors.MidiError;
import com.hypercube.workshop.midiworkshop.api.listener.MidiListener;
import com.hypercube.workshop.midiworkshop.api.midi.firewall.MidiFirewallRule;
import com.hypercube.workshop.midiworkshop.api.ports.remote.msg.*;
import com.hypercube.workshop.midiworkshop.api.sysex.library.device.MidiDeviceDefinition;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.sound.midi.ShortMessage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@Slf4j
@Service
public class NetworkServer {
    private static final int THREAD_POOL_SIZE = 10;
    @Getter
    private final NetworkServerConfig config;
    private final NetworkServerSecurity security;
    private final MidiDispatcher midiDispatcher = new MidiDispatcher(this);
    private final ExecutorService executor = Executors.newFixedThreadPool(4);
    @Getter
    private final Map<Long, NetworkServerSession> sessions = new ConcurrentHashMap<>();
    /**
     * Guards the password generation and the session map when a session is opened or expired.
     * <p>This closes the race where a password change happens between the authentication check and
     * the session registration. Password changes are rare (a reservation starts or stops), so
     * waiting for a session opening is acceptable.</p>
     */
    private final Object passwordLock = new Object();
    private volatile boolean shutdown = false;
    private int listenPort;

    public NetworkServer(NetworkServerConfig config, @Value("${midi.server.password:}") String password) {
        this.config = config;
        this.security = new NetworkServerSecurity(password);
    }

    public void start(int port) {
        listenPort = port;
        Thread dispatcher = new Thread(this::dispatcherThread);
        dispatcher.setPriority(Thread.MAX_PRIORITY);
        dispatcher.start();
        Thread tcpServer = new Thread(this::tcpListener);
        tcpServer.start();
        Thread udpServer = new Thread(this::udpListener);
        udpServer.start();
        Thread shutdownHook = new Thread(() -> {
            log.info("JVM Shutdown...");
            shutdown = true;
            executor.shutdown();
        });
        Runtime.getRuntime()
                .addShutdownHook(shutdownHook);
        try {
            udpServer.join();
            tcpServer.join();
            dispatcher.join();
            log.info("MIDIUDPProxy done");
        } catch (InterruptedException e) {
            log.info("Interrupted");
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

    private void tcpListener() {
        log.info("TCP listener started, Wait TCP clients on port {}", listenPort);
        try (ExecutorService pool = Executors.newFixedThreadPool(THREAD_POOL_SIZE)) {
            try {
                try (ServerSocket serverSocket = new ServerSocket()) {
                    serverSocket.setReuseAddress(true);
                    serverSocket.bind(new java.net.InetSocketAddress(listenPort));
                    while (!shutdown) {
                        Socket clientSocket = serverSocket.accept();
                        pool.execute(() -> tcpThread(clientSocket));
                    }
                }
            } catch (Exception e) {
                log.error("Unexpected error in TCP listener", e);
            } finally {
                pool.shutdown();
            }
        }
        shutdown();
        log.info("TCP listener terminated");
    }

    private void shutdown() {
        shutdown = true;
    }

    private void tcpThread(Socket clientSocket) {
        log.info("TCP Client connected: {}", clientSocket.getRemoteSocketAddress()
                .toString());
        Long networkId = null;
        String hexNetworkId = null;
        boolean sessionOpened = false;
        try {
            var in = clientSocket.getInputStream();
            while (!shutdown) {
                try {
                    NetworkMessage msg = NetworkMessage.deserialize(NetWorkMessageOrigin.TCP, in);
                    if (msg instanceof OpenSesssionNetworkMessage openMsg) {
                        if (sessionOpened) {
                            log.warn("TCP client {} tried to open a second session", clientSocket.getRemoteSocketAddress());
                            break;
                        }
                        // The password is checked before any resource is allocated.
                        if (!onOpenSession(clientSocket, openMsg)) {
                            break;
                        }
                        networkId = openMsg.getNetworkId();
                        hexNetworkId = openMsg.getHexNetworkId();
                        sessionOpened = true;
                    } else if (msg instanceof CloseSessionNetworkMessage closeMsg) {
                        onCloseSession(closeMsg.getNetworkId(), clientSocket);
                        networkId = null;
                        hexNetworkId = null;
                        sessionOpened = false;
                        break; // session close event received, exit this thread
                    } else if (msg instanceof MidiNetworkMessage midiMsg) {
                        onNetworkMidiEvent(midiMsg);
                    } else if (msg instanceof SessionErrorNetworkMessage) {
                        log.warn("Unexpected session error message received from {}", clientSocket.getRemoteSocketAddress());
                        break;
                    }
                } catch (Exception e) {
                    log.error("Error processing TCP network packet from {}: {}", clientSocket.getRemoteSocketAddress()
                            .toString(), e.getMessage());
                    break;
                }
            }
        } catch (Exception e) {
            log.error("Fatal error in TCP thread {}", clientSocket.getRemoteSocketAddress()
                    .toString(), e);
        } finally {
            if (sessionOpened) {
                // Unexpected termination, clean up the session
                log.warn("TCP thread for networkId {} terminated unexpectedly, cleaning up session", hexNetworkId);
                onCloseSession(networkId, clientSocket);
            }
            closeSocket(clientSocket);
        }
        log.info("TCP thread {} terminated", clientSocket.getRemoteSocketAddress()
                .toString());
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
            synchronized (session.getClientSocket()) {
                msg.serialize(session.getClientSocket()
                        .getOutputStream());
            }
        } catch (IOException e) {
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
     * Close the session only when it still belongs to this TCP connection.
     * <p>This prevents an old TCP thread from removing a newer session that reused the same
     * network id.</p>
     */
    private void onCloseSession(long networkId, Socket clientSocket) {
        log.info("close session %08X".formatted(networkId));
        NetworkServerSession session = getSessions().get(networkId);
        if (session != null && session.getClientSocket() == clientSocket) {
            if (getSessions().remove(networkId, session)) {
                closeSessionResources(session);
            }
        }
    }

    /**
     * Expire a session after a password change. The TCP client is notified, then the socket is
     * closed so it cannot send anything else. UDP packets from this session are dropped because the
     * session is no longer in the map.
     */
    private void forceDisconnect(NetworkServerSession session, String reason) {
        if (!getSessions().remove(session.getNetworkId(), session)) {
            return;
        }
        log.info("Expire network session {}: {}", session.getNetworkId(), reason);
        sendSessionError(session.getClientSocket(), new SessionErrorNetworkMessage(NetWorkMessageOrigin.TCP, session.getNetworkId(),
                NetworkMessageType.SESSION_EXPIRED, reason));
        closeSessionResources(session);
        closeSocket(session.getClientSocket());
    }

    private static void closeSessionResources(NetworkServerSession session) {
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
        }
    }

    private void sendSessionError(Socket clientSocket, SessionErrorNetworkMessage msg) {
        if (clientSocket == null || clientSocket.isClosed()) {
            return;
        }
        try {
            synchronized (clientSocket) {
                OutputStream out = clientSocket.getOutputStream();
                msg.serialize(out);
                out.flush();
            }
        } catch (IOException e) {
            log.warn("Unable to send session error to {}: {}", clientSocket.getRemoteSocketAddress(), e.getMessage());
        }
    }

    private static void closeSocket(Socket socket) {
        if (socket == null) {
            return;
        }
        try {
            socket.close();
        } catch (IOException e) {
            log.error("Error closing socket", e);
        }
    }

    private boolean onOpenSession(Socket clientSocket, OpenSesssionNetworkMessage msg) {
        synchronized (passwordLock) {
            if (!security.authenticate(msg.getPassword())) {
                log.warn("Rejected network session {} from {}: invalid password", msg.getHexNetworkId(), clientSocket.getRemoteSocketAddress());
                sendSessionError(clientSocket, new SessionErrorNetworkMessage(NetWorkMessageOrigin.TCP, msg.getNetworkId(),
                        NetworkMessageType.AUTHENTICATION_FAILED, "Invalid password"));
                return false;
            }

            // clean up existing session if any
            NetworkServerSession previous = getSessions().remove(msg.getNetworkId());
            if (previous != null) {
                log.info("Clean up existing session for {}", msg.getHexNetworkId());
                if (previous.getClientSocket() != null && previous.getClientSocket() != clientSocket) {
                    sendSessionError(previous.getClientSocket(), new SessionErrorNetworkMessage(NetWorkMessageOrigin.TCP, previous.getNetworkId(),
                            NetworkMessageType.SESSION_EXPIRED, "Session replaced"));
                    closeSocket(previous.getClientSocket());
                }
                closeSessionResources(previous);
            }

            MidiDeviceDefinition device = config.getDeviceByNetworkId(msg.getNetworkId());
            var inputPort = config
                    .midiPortsManager()
                    .getInput(device.getInputMidiDevice())
                    .orElse(null);
            if (inputPort == null) {
                inputPort = config
                        .midiPortsManager()
                        .getInput("debug")
                        .orElse(null);
            }
            NetworkServerSession session = new NetworkServerSession(clientSocket, msg.getNetworkId(), inputPort, security.getGeneration());
            getSessions()
                    .put(msg.getNetworkId(), session);
            try {
                log.info("open session {}", msg.getHexNetworkId());
                if (inputPort == null) {
                    log.warn("No Midi input port found for device '{}'", device.getDeviceName());
                } else {
                    log.info("Listening Midi port {}", inputPort.getName());
                    inputPort.open();
                    // TODO: release this listener
                    MidiListener listener = (midiInDevice, event) -> onRealMidiEvent(session, event);
                    session.setHardwareMidiListener(listener);
                    inputPort.addListener(listener);
                }
            } catch (RuntimeException e) {
                getSessions().remove(msg.getNetworkId(), session);
                closeSessionResources(session);
                throw e;
            }
            return true;
        }
    }


    private void udpListener() {
        log.info("UDP Listener started, Wait UDP clients on port {}", listenPort);
        try (DatagramSocket serverSocket = new DatagramSocket(null)) {
            serverSocket.setReuseAddress(true);
            serverSocket.bind(new java.net.InetSocketAddress(listenPort));
            byte[] receiveData = new byte[65507];
            DatagramPacket receivePacket = new DatagramPacket(receiveData, receiveData.length);
            while (!shutdown) {
                serverSocket.receive(receivePacket);
                executor.execute(() -> onNewUDPPacket(receivePacket));
            }
        } catch (Exception e) {
            log.error("Unexpected error in UDP listener", e);
        }
        shutdown();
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
        } finally {
            log.info("DispatcherThread terminated");
        }
    }
}
