package com.hypercube.mpm.app;

import com.hypercube.mpm.app.websocket.MpmWebSocketEndpoint;
import com.hypercube.mpm.app.websocket.MpmWebSocketHub;
import com.hypercube.mpm.app.websocket.TunnelAttachment;
import com.hypercube.mpm.app.websocket.TunnelFrameListener;
import com.hypercube.mpm.config.ClientSettings;
import com.hypercube.mpm.sonobus.tunnel.core.LocalTunnelClient;
import com.hypercube.mpm.sonobus.tunnel.core.SonoBusTunnelConfig;
import com.hypercube.mpm.sonobus.tunnel.core.TunnelSender;
import com.hypercube.mpm.sonobus.tunnel.net.UdpSocketFactory;
import com.hypercube.mpm.sonobus.tunnel.protocol.OscAooCodec;
import com.hypercube.mpm.sonobus.tunnel.protocol.TunnelFrame;
import com.hypercube.mpm.sonobus.tunnel.protocol.TunnelFrameCodec;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Client-side SonoBus tunnel: listens locally for SonoBus (standalone or VST), pushes the
 * tunnelled traffic on the shared MPM WebSocket, and lets SonoBus connect to
 * {@code 127.0.0.1:<sonoBusTunnelLocalPort>} instead of the server public address.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SonoBusTunnelClientService {
    private final TunnelFrameCodec codec;
    private final OscAooCodec oscCodec;
    private final UdpSocketFactory udpSocketFactory;
    private final MpmWebSocketHub hub;

    private final Object helloLock = new Object();
    private volatile boolean running;
    private volatile LocalTunnelClient localClient;
    private volatile TunnelAttachment attachment;
    private volatile TunnelAttachment openAttachment;
    private volatile boolean helloPending = true;
    private volatile String lastError;
    private volatile Thread inboundThread;
    private volatile BlockingQueue<InboundEvent> inboundQueue;
    private volatile Thread heartbeatThread;
    private volatile String activeSessionName = "";
    private volatile String activePassword = "";
    private volatile String activeClientId = "";
    private final AtomicLong lastOutboundActivityNanos = new AtomicLong();
    private volatile long heartbeatIdleMs = 10_000;
    private volatile long heartbeatCheckIntervalMs = 1_000;

    private record InboundEvent(TunnelFrame frame, String closedReason) {
    }

    /**
     * Test hook: shorten the heartbeat timings.
     */
    public void setHeartbeatTimings(long idleMs, long checkIntervalMs) {
        this.heartbeatIdleMs = idleMs;
        this.heartbeatCheckIntervalMs = checkIntervalMs;
    }

    public synchronized void start(ClientSettings settings) {
        stop();
        SonoBusTunnelConfig config = SonoBusTunnelConfig.forClient(
                settings.getSonoBusTunnelLocalPort(),
                settings.getSonoBusTunnelPeerPort(),
                settings.getSonoBusTunnelMaxPeerPorts(),
                settings.getSonoBusTunnelAdvertiseHost());
        URI endpoint = MpmWebSocketEndpoint.from(settings);
        String sessionName = settings.getSessionName() == null ? "" : settings.getSessionName()
                .trim();
        String password = settings.getPassword() == null ? "" : settings.getPassword();
        String clientId = settings.getClientId() == null ? "" : settings.getClientId();
        activeSessionName = sessionName;
        activePassword = password;
        activeClientId = clientId;
        LocalTunnelClient client = new LocalTunnelClient(codec, oscCodec, udpSocketFactory);
        BlockingQueue<InboundEvent> queue = new LinkedBlockingQueue<>();
        inboundQueue = queue;
        TunnelSender sender = new TunnelSender() {
            @Override
            public boolean isOpen() {
                TunnelAttachment current = openAttachment;
                return current != null && current.isOpen();
            }

            @Override
            public boolean send(TunnelFrame frame) {
                synchronized (helloLock) {
                    TunnelAttachment current = openAttachment;
                    if (current == null || !current.isOpen()) {
                        return false;
                    }
                    if (!sendHelloLocked(current, sessionName, password)) {
                        return false;
                    }
                    boolean sent = current.send(codec.encode(frame));
                    if (sent) {
                        touchOutboundActivity();
                    }
                    return sent;
                }
            }

            @Override
            public boolean awaitOpen(long timeoutMs) throws InterruptedException {
                long deadline = System.currentTimeMillis() + timeoutMs;
                while (true) {
                    TunnelAttachment current = openAttachment;
                    if (current != null && current.isOpen()) {
                        synchronized (helloLock) {
                            return sendHelloLocked(current, sessionName, password);
                        }
                    }
                    long remaining = deadline - System.currentTimeMillis();
                    if (remaining <= 0) {
                        return false;
                    }
                    if (current != null) {
                        if (current.awaitOpen(remaining)) {
                            synchronized (helloLock) {
                                return sendHelloLocked(current, sessionName, password);
                            }
                        }
                    } else {
                        Thread.sleep(Math.min(remaining, 10));
                    }
                }
            }
        };
        TunnelFrameListener listener = new TunnelFrameListener() {
            @Override
            public void onTunnelOpen(TunnelAttachment current) {
                synchronized (helloLock) {
                    openAttachment = current;
                    helloPending = true;
                }
                touchOutboundActivity();
                log.info("SonoBus tunnel WebSocket channel open on {} (local SonoBus server {}:{})",
                        endpoint, config.localHost(), config.localPort());
            }

            @Override
            public void onTunnelBinary(byte[] payload) {
                try {
                    TunnelFrame frame = codec.decode(payload);
                    if (frame.getType() == com.hypercube.mpm.sonobus.tunnel.protocol.FrameType.PONG
                            || frame.getType() == com.hypercube.mpm.sonobus.tunnel.protocol.FrameType.PING) {
                        return;
                    }
                    queue.offer(new InboundEvent(frame, null));
                } catch (RuntimeException e) {
                    log.warn("Invalid SonoBus tunnel frame from server: {}", e.getMessage());
                }
            }

            @Override
            public void onTunnelClosed(String reason) {
                log.debug("SonoBus tunnel WebSocket channel closed: {}", reason);
                synchronized (helloLock) {
                    helloPending = true;
                }
                queue.offer(new InboundEvent(null, reason));
            }
        };
        inboundThread = Thread.ofVirtual()
                .name("sonobus-tunnel-client-inbound")
                .start(() -> processInboundEvents(client, queue));
        localClient = client;
        TunnelAttachment created = null;
        try {
            client.start(config, sender);
            created = hub.attachTunnel(endpoint, listener);
            attachment = created;
            lastError = null;
            running = true;
            touchOutboundActivity();
            heartbeatThread = Thread.ofVirtual()
                    .name("sonobus-tunnel-client-heartbeat")
                    .start(this::heartbeatLoop);
            log.info("SonoBus tunnel client enabled: SonoBus must use {}:{} (WebSocket {})",
                    config.localHost(), config.localPort(), endpoint);
        } catch (RuntimeException e) {
            if (created != null) {
                created.detach();
            }
            attachment = null;
            openAttachment = null;
            localClient = null;
            client.stop();
            throw e;
        }
    }

    public synchronized void stop() {
        running = false;
        LocalTunnelClient client = localClient;
        TunnelAttachment current = attachment;
        Thread consumer = inboundThread;
        BlockingQueue<InboundEvent> queue = inboundQueue;
        Thread heartbeat = heartbeatThread;
        localClient = null;
        attachment = null;
        inboundThread = null;
        inboundQueue = null;
        heartbeatThread = null;
        synchronized (helloLock) {
            openAttachment = null;
            helloPending = true;
        }
        if (heartbeat != null) {
            heartbeat.interrupt();
        }
        if (consumer != null) {
            consumer.interrupt();
        }
        if (queue != null) {
            queue.clear();
        }
        if (client != null) {
            client.stop();
        }
        if (current != null) {
            current.detach();
        }
    }

    public boolean isRunning() {
        LocalTunnelClient client = localClient;
        return running && client != null && client.isRunning();
    }

    public String getLastError() {
        return lastError;
    }

    /**
     * Processes inbound tunnel events off the WebSocket reader thread: closing a local SonoBus
     * session sends a tunnel frame, which must not be done re-entrantly from a WebSocket callback.
     * A single virtual thread preserves the order of the frames.
     */
    private void processInboundEvents(LocalTunnelClient client, BlockingQueue<InboundEvent> queue) {
        while (!Thread.currentThread()
                .isInterrupted()) {
            InboundEvent event;
            try {
                event = queue.take();
            } catch (InterruptedException e) {
                Thread.currentThread()
                        .interrupt();
                return;
            }
            try {
                if (event.closedReason() != null) {
                    client.closeCurrentSession("tunnel WebSocket closed: " + event.closedReason());
                    continue;
                }
                TunnelFrame frame = event.frame();
                if (frame == null) {
                    continue;
                }
                if (frame.getType() == com.hypercube.mpm.sonobus.tunnel.protocol.FrameType.ERROR) {
                    String message = new String(frame.getPayload(), StandardCharsets.UTF_8);
                    lastError = message;
                    log.warn("SonoBus tunnel server error: {}", message);
                    client.closeCurrentSession("tunnel server error: " + message);
                    continue;
                }
                if (frame.getType() == com.hypercube.mpm.sonobus.tunnel.protocol.FrameType.PING
                        || frame.getType() == com.hypercube.mpm.sonobus.tunnel.protocol.FrameType.PONG) {
                    continue;
                }
                client.onFrame(frame);
            } catch (RuntimeException e) {
                log.warn("Failed to process SonoBus tunnel event: {}", e.getMessage());
            }
        }
    }

    private void touchOutboundActivity() {
        lastOutboundActivityNanos.set(System.nanoTime());
    }

    /**
     * Sends a tunnel PING when this client has not sent any tunnel frame for the configured idle
     * delay, so the server always observes inbound activity on a healthy tunnel even when it is
     * only receiving audio. Continuous client-to-server traffic suppresses the heartbeat.
     */
    private void heartbeatLoop() {
        while (running && !Thread.currentThread()
                .isInterrupted()) {
            try {
                Thread.sleep(heartbeatCheckIntervalMs);
            } catch (InterruptedException e) {
                Thread.currentThread()
                        .interrupt();
                return;
            }
            long now = System.nanoTime();
            long idleTimeoutNanos = heartbeatIdleMs * 1_000_000L;
            if (now - lastOutboundActivityNanos.get() < idleTimeoutNanos) {
                continue;
            }
            try {
                synchronized (helloLock) {
                    TunnelAttachment current = openAttachment;
                    if (!running || current == null || !current.isOpen()) {
                        continue;
                    }
                    if (now - lastOutboundActivityNanos.get() < idleTimeoutNanos) {
                        continue;
                    }
                    if (!sendHelloLocked(current, activeSessionName, activePassword)) {
                        continue;
                    }
                    if (current.send(codec.encode(TunnelFrame.ping()))) {
                        touchOutboundActivity();
                        log.debug("Sent SonoBus tunnel heartbeat PING");
                    }
                }
            } catch (RuntimeException e) {
                log.debug("Unable to send SonoBus tunnel heartbeat: {}", e.getMessage());
            }
        }
    }

    /**
     * Sends the tunnel HELLO frame once per WebSocket connection, before any other tunnel frame.
     */
    private boolean sendHelloLocked(TunnelAttachment current, String sessionName, String password) {
        if (!helloPending) {
            return true;
        }
        if (!current.send(codec.encode(TunnelFrame.hello(sessionName, password, activeClientId)))) {
            return false;
        }
        helloPending = false;
        touchOutboundActivity();
        log.info("SonoBus tunnel HELLO sent for session '{}'", sessionName);
        return true;
    }
}
