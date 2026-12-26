package com.hypercube.mpm.app;

import com.hypercube.mpm.app.websocket.SpringMpmWebSocketHandler;
import com.hypercube.mpm.app.websocket.SpringWebSocketSession;
import com.hypercube.mpm.app.websocket.TunnelWebSocketListener;
import com.hypercube.mpm.sonobus.tunnel.core.RemoteTunnelSession;
import com.hypercube.mpm.sonobus.tunnel.core.SonoBusTunnelConfig;
import com.hypercube.mpm.sonobus.tunnel.core.TunnelSender;
import com.hypercube.mpm.sonobus.tunnel.net.TcpSocketFactory;
import com.hypercube.mpm.sonobus.tunnel.net.UdpSocketFactory;
import com.hypercube.mpm.sonobus.tunnel.protocol.FrameType;
import com.hypercube.mpm.sonobus.tunnel.protocol.OscAooCodec;
import com.hypercube.mpm.sonobus.tunnel.protocol.TunnelFrame;
import com.hypercube.mpm.sonobus.tunnel.protocol.TunnelFrameCodec;
import com.hypercube.mpm.sonobus.tunnel.protocol.TunnelHello;
import com.hypercube.workshop.midiworkshop.api.ports.remote.websocket.MidiWebSocketSession;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Server-side SonoBus tunnel multiplexed on the MPM WebSocket endpoint.
 * <p>Each WebSocket connection gets at most one {@link RemoteTunnelSession} targeting the local
 * SonoBus embedded connection server ({@code 127.0.0.1:10999}). A tunnel is only created after a
 * valid {@code HELLO} frame carrying the active MPM session name and password. Closing a tunnel
 * session never closes the shared WebSocket.</p>
 * <p>A server watchdog closes tunnel sessions that show no inbound frame for the heartbeat
 * timeout, so a dead client (for example after a network drop behind a WebSocket proxy) cannot
 * leave a
 * ghost peer in SonoBus. Healthy clients send a tunnel PING whenever they have no outbound
 * tunnel traffic, so one-way server-to-client audio keeps the tunnel alive. A reconnection with
 * the same client id evicts the previous tunnel session immediately.</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SonoBusTunnelServerService implements TunnelWebSocketListener {
    private static final long DEFAULT_HEARTBEAT_TIMEOUT_MS = 45_000;
    private static final long DEFAULT_WATCHDOG_INTERVAL_MS = 1_000;

    private final TunnelFrameCodec codec;
    private final OscAooCodec oscCodec;
    private final TcpSocketFactory tcpSocketFactory;
    private final UdpSocketFactory udpSocketFactory;
    private final SpringMpmWebSocketHandler handler;

    private final Map<String, ServerSession> sessions = new ConcurrentHashMap<>();
    private final Map<String, ServerSession> sessionsByClientId = new ConcurrentHashMap<>();
    private volatile boolean active;
    private volatile String sessionName = "";
    private volatile String password = "";
    private volatile String lastError;
    private volatile SonoBusTunnelConfig config = SonoBusTunnelConfig.forServer("127.0.0.1", 10999);
    private volatile long heartbeatTimeoutMs = DEFAULT_HEARTBEAT_TIMEOUT_MS;
    private volatile long watchdogIntervalMs = DEFAULT_WATCHDOG_INTERVAL_MS;
    private volatile Thread watchdogThread;

    /**
     * Test hook: shorten the heartbeat timings.
     */
    public void setHeartbeatTimings(long timeoutMs, long watchdogIntervalMs) {
        this.heartbeatTimeoutMs = timeoutMs;
        this.watchdogIntervalMs = watchdogIntervalMs;
    }

    public synchronized void start(String sessionName, String password) {
        start(sessionName, password, "127.0.0.1", 10999);
    }

    public synchronized void start(String sessionName, String password, String targetHost, int targetPort) {
        stop();
        this.sessionName = sessionName == null ? "" : sessionName.trim();
        this.password = password == null ? "" : password;
        this.config = SonoBusTunnelConfig.forServer(targetHost, targetPort);
        this.lastError = null;
        this.active = true;
        handler.attachTunnel(this);
        watchdogThread = Thread.ofVirtual()
                .name("sonobus-tunnel-server-watchdog")
                .start(this::watchdogLoop);
        log.info("SonoBus tunnel server enabled on /mpm (target {}:{})", config.targetHost(), config.targetPort());
    }

    public synchronized void stop() {
        active = false;
        Thread watchdog = watchdogThread;
        watchdogThread = null;
        if (watchdog != null) {
            watchdog.interrupt();
        }
        handler.detachTunnel();
        for (ServerSession session : List.copyOf(sessions.values())) {
            // Close the tunnelled SonoBus TCP connection only. The shared MPM WebSocket must stay
            // open so NetworkServer can still send CLOSE_SESSION to the remote clients before the
            // WebSocket is closed gracefully.
            session.closeTunnelOnly("tunnel server stopping");
        }
        sessions.clear();
        sessionsByClientId.clear();
        log.info("SonoBus tunnel server disabled");
    }

    public boolean isActive() {
        return active;
    }

    public String getLastError() {
        return lastError;
    }

    @Override
    public void onOpen(MidiWebSocketSession session) {
        // The tunnel session is created lazily on the first HELLO frame.
    }

    @Override
    public void onBinary(MidiWebSocketSession session, byte[] payload) {
        if (!active) {
            return;
        }
        sessions.computeIfAbsent(session.id(), id -> new ServerSession(id, session))
                .onPayload(payload);
    }

    @Override
    public void onClose(MidiWebSocketSession session) {
        ServerSession current = sessions.remove(session.id());
        if (current != null) {
            current.closeTunnelOnly("WebSocket closed");
        }
    }

    @Override
    public void onError(MidiWebSocketSession session, Throwable error) {
        if (session != null) {
            onClose(session);
        }
    }

    private void watchdogLoop() {
        while (active && !Thread.currentThread()
                .isInterrupted()) {
            try {
                Thread.sleep(watchdogIntervalMs);
            } catch (InterruptedException e) {
                Thread.currentThread()
                        .interrupt();
                return;
            }
            long now = System.nanoTime();
            long timeoutNanos = heartbeatTimeoutMs * 1_000_000L;
            for (ServerSession session : List.copyOf(sessions.values())) {
                if (session.isTimedOut(now, timeoutNanos)) {
                    log.warn("[{}] Closing SonoBus tunnel session after {} ms without activity",
                            session.id, heartbeatTimeoutMs);
                    sessions.remove(session.id, session);
                    session.closeAndSocket("tunnel heartbeat timeout");
                }
            }
        }
    }

    private boolean credentialsMatch(TunnelHello hello) {
        if (!sessionName.equals(hello.getSessionName() == null ? "" : hello.getSessionName()
                .trim())) {
            return false;
        }
        byte[] expected = password.getBytes(StandardCharsets.UTF_8);
        byte[] candidate = (hello.getPassword() == null ? "" : hello.getPassword()).getBytes(StandardCharsets.UTF_8);
        return MessageDigest.isEqual(expected, candidate);
    }

    private void sendError(MidiWebSocketSession session, String message) {
        lastError = message;
        try {
            if (session.isOpen()) {
                session.sendBinary(codec.encode(TunnelFrame.error(message)));
            }
        } catch (RuntimeException e) {
            log.debug("Unable to send tunnel error on {}: {}", session.id(), e.getMessage());
        }
    }

    private final class ServerSession {
        private final String id;
        private final MidiWebSocketSession socket;
        private RemoteTunnelSession tunnel;
        private boolean authenticated;
        private boolean denied;
        private boolean closed;
        private String clientId = "";
        private volatile long lastInboundNanos = System.nanoTime();

        private ServerSession(String id, MidiWebSocketSession socket) {
            this.id = id;
            this.socket = socket;
        }

        private void touchInbound() {
            lastInboundNanos = System.nanoTime();
        }

        private boolean isTimedOut(long now, long timeoutNanos) {
            return now - lastInboundNanos > timeoutNanos;
        }

        private synchronized void onPayload(byte[] payload) {
            if (denied || closed) {
                return;
            }
            TunnelFrame frame;
            try {
                frame = codec.decode(payload);
            } catch (RuntimeException e) {
                log.warn("[{}] Invalid SonoBus tunnel frame: {}", id, e.getMessage());
                return;
            }
            touchInbound();
            if (frame.getType() == FrameType.HELLO) {
                handleHello(frame);
                return;
            }
            if (!authenticated) {
                deny("SonoBus tunnel HELLO required");
                return;
            }
            if (frame.getType() == FrameType.PING) {
                sendClientFrame(TunnelFrame.pong());
                return;
            }
            if (frame.getType() == FrameType.PONG) {
                return;
            }
            if (frame.getType() == FrameType.SESSION_CLOSE) {
                if (tunnel != null) {
                    tunnel.close("client closed the local SonoBus connection");
                }
                return;
            }
            if (frame.getType() == FrameType.SESSION_OPEN) {
                handleSessionOpen();
                return;
            }
            if (tunnel == null || tunnel.isClosed()) {
                if (!openTunnel(false)) {
                    return;
                }
            }
            tunnel.onFrame(frame);
        }

        private void handleHello(TunnelFrame frame) {
            if (authenticated) {
                return;
            }
            TunnelHello hello;
            try {
                hello = TunnelHello.decode(frame.getPayload());
            } catch (RuntimeException e) {
                deny("Invalid SonoBus tunnel HELLO");
                return;
            }
            if (!active || !credentialsMatch(hello)) {
                log.warn("[{}] Rejected SonoBus tunnel: invalid session name or password", id);
                deny("SonoBus tunnel authentication failed");
                return;
            }
            authenticated = true;
            clientId = hello.getClientId() == null ? "" : hello.getClientId()
                    .trim();
            log.info("[{}] SonoBus tunnel authenticated (session '{}', client {})",
                    id, sessionName, clientId.isBlank() ? "<unknown>" : clientId);
            if (!clientId.isBlank()) {
                ServerSession previous = sessionsByClientId.put(clientId, this);
                if (previous != null && previous != this) {
                    log.info("[{}] Evicting previous SonoBus tunnel session {} for client {}",
                            id, previous.id, clientId);
                    sessions.remove(previous.id, previous);
                    previous.closeAndSocket("replaced by a new connection with the same client id");
                }
            }
        }

        private void handleSessionOpen() {
            if (tunnel != null) {
                tunnel.close("replaced by a new local SonoBus connection");
            }
            openTunnel(true);
        }

        private boolean openTunnel(boolean acknowledge) {
            TunnelSender sender = new TunnelSender() {
                @Override
                public boolean isOpen() {
                    return socket.isOpen();
                }

                @Override
                public boolean send(TunnelFrame outbound) {
                    if (!socket.isOpen()) {
                        return false;
                    }
                    try {
                        socket.sendBinary(codec.encode(outbound));
                        return true;
                    } catch (RuntimeException e) {
                        return false;
                    }
                }
            };
            try {
                RemoteTunnelSession created = new RemoteTunnelSession(id, sender, config, codec,
                        tcpSocketFactory, udpSocketFactory);
                if (acknowledge) {
                    created.connect();
                    tunnel = created;
                    if (created.isClosed()) {
                        return false;
                    }
                    // The acknowledgement must reach the client before any byte coming from the
                    // new SonoBus connection server.
                    sendClientFrame(TunnelFrame.sessionOpen());
                    created.startReader();
                } else {
                    created.start();
                    tunnel = created;
                }
                log.info("[{}] SonoBus tunnel session started (session '{}', target {}:{})",
                        id, sessionName, config.targetHost(), config.targetPort());
                return !created.isClosed();
            } catch (RuntimeException e) {
                deny("Cannot create SonoBus tunnel session: " + e.getMessage());
                return false;
            }
        }

        private void sendClientFrame(TunnelFrame frame) {
            try {
                if (socket.isOpen()) {
                    socket.sendBinary(codec.encode(frame));
                }
            } catch (RuntimeException e) {
                log.debug("[{}] Unable to send tunnel frame {}: {}", id, frame.getType(), e.getMessage());
            }
        }

        private void deny(String message) {
            denied = true;
            sendError(socket, message);
        }

        /**
         * Close the tunnelled SonoBus TCP/UDP resources and forget this tunnel session, leaving
         * the shared MPM WebSocket open.
         */
        private void closeTunnelOnly(String reason) {
            close(reason, false);
        }

        /**
         * Close the tunnelled resources and force-close the shared WebSocket. Used for dead
         * clients (heartbeat timeout) and evicted duplicate connections.
         */
        private void closeAndSocket(String reason) {
            close(reason, true);
        }

        private synchronized void close(String reason, boolean closeWebSocket) {
            if (closed) {
                return;
            }
            closed = true;
            denied = true;
            sessions.remove(id, this);
            if (!clientId.isBlank()) {
                sessionsByClientId.remove(clientId, this);
            }
            if (tunnel != null) {
                tunnel.close(reason);
            }
            if (closeWebSocket) {
                Thread.ofVirtual()
                        .name("mpm-ws-close-" + id)
                        .start(() -> {
                            if (socket instanceof SpringWebSocketSession springSession) {
                                springSession.closeNow();
                            } else {
                                socket.close();
                            }
                        });
            }
        }
    }
}
