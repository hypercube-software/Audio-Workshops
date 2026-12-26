package com.hypercube.mpm.app.websocket;

import com.hypercube.mpm.sonobus.tunnel.protocol.TunnelFrameCodec;
import com.hypercube.workshop.midiworkshop.api.ports.remote.websocket.MidiWebSocketClient;
import com.hypercube.workshop.midiworkshop.api.ports.remote.websocket.MidiWebSocketListener;
import com.hypercube.workshop.midiworkshop.api.ports.remote.websocket.MidiWebSocketSession;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import jakarta.websocket.ContainerProvider;
import jakarta.websocket.WebSocketContainer;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.BinaryMessage;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.PingMessage;
import org.springframework.web.socket.PongMessage;
import org.springframework.web.socket.WebSocketHttpHeaders;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.client.standard.StandardWebSocketClient;
import org.springframework.web.socket.handler.AbstractWebSocketHandler;

import java.io.IOException;
import java.net.SocketAddress;
import java.net.URI;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.PriorityBlockingQueue;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Owns the physical WebSocket connections of the MPM client and multiplexes the MPM protocol and
 * the SonoBus tunnel on the same connection.
 * <p>Both protocols are self-identifying: MPM messages start with a {@code NetworkMessageType}
 * ordinal (0..6), tunnel frames start with the {@code ST} magic. The hub demultiplexes incoming
 * binary frames, serializes outgoing frames, tracks activity to send an idle-only WebSocket ping
 * (an idle WebSocket proxy may close the connection after about 100 seconds without traffic)
 * and reconnects when a
 * tunnel listener is waiting for a connection.</p>
 */
@Slf4j
@Component
public class MpmWebSocketHub {
    private static final int MAX_BINARY_MESSAGE_SIZE = 1024 * 1024;
    private static final int MAX_TEXT_MESSAGE_SIZE = 64 * 1024;
    private static final long CONNECT_TIMEOUT_MS = 10_000;
    private static final long IDLE_PING_MS = 30_000;
    private static final long PONG_TIMEOUT_MS = 10_000;
    private static final long WATCHDOG_INTERVAL_MS = 1_000;
    private static final int MAX_OUTBOUND_MESSAGES = 4096;

    private final Map<URI, SharedConnection> connections = new ConcurrentHashMap<>();
    private final AtomicBoolean running = new AtomicBoolean(true);
    private Thread watchdog;

    @PostConstruct
    void init() {
        watchdog = Thread.ofVirtual()
                .name("mpm-ws-watchdog")
                .start(this::watchdogLoop);
    }

    @PreDestroy
    void shutdown() {
        running.set(false);
        Thread thread = watchdog;
        if (thread != null) {
            thread.interrupt();
        }
        for (SharedConnection connection : List.copyOf(connections.values())) {
            connection.closeQuietly("MPM client stopping");
        }
        connections.clear();
    }

    /**
     * Keeps the physical WebSocket open until {@link #release(URI)} is called, even when no MIDI
     * session or tunnel listener is attached yet (for example between session discovery and the
     * SonoBus launch).
     */
    public void retain(URI uri) {
        SharedConnection connection = connectionFor(uri);
        synchronized (connection.lock) {
            connection.retainCount++;
        }
        connection.ensureConnectAsync();
    }

    /**
     * Releases a previous {@link #retain(URI)}.
     */
    public void release(URI uri) {
        SharedConnection connection = connections.get(uri);
        if (connection != null) {
            connection.release();
        }
    }

    /**
     * Creates a logical MPM client view over the shared physical WebSocket(s).
     */
    public MidiWebSocketClient createMidiClient() {
        return new HubMidiWebSocketClient();
    }

    /**
     * Attaches the SonoBus tunnel channel to the shared WebSocket used for the given endpoint.
     */
    public TunnelAttachment attachTunnel(URI uri, TunnelFrameListener listener) {
        SharedConnection connection = connectionFor(uri);
        TunnelAttachmentImpl attachment = new TunnelAttachmentImpl(connection, listener);
        connection.addTunnelAttachment(attachment);
        return attachment;
    }

    private SharedConnection connectionFor(URI uri) {
        return connections.computeIfAbsent(uri, SharedConnection::new);
    }

    private void watchdogLoop() {
        while (running.get()) {
            try {
                Thread.sleep(WATCHDOG_INTERVAL_MS);
            } catch (InterruptedException e) {
                Thread.currentThread()
                        .interrupt();
                return;
            }
            long now = System.currentTimeMillis();
            for (SharedConnection connection : List.copyOf(connections.values())) {
                try {
                    connection.tick(now);
                } catch (RuntimeException e) {
                    log.debug("WebSocket watchdog error on {}: {}", connection.uri, e.getMessage());
                }
            }
        }
    }

    private final class HubMidiWebSocketClient implements MidiWebSocketClient {
        private final AtomicBoolean closed = new AtomicBoolean(false);
        private volatile MpmSessionView session;

        @Override
        public void connect(URI uri, Map<String, String> headers, MidiWebSocketListener listener) {
            if (closed.get()) {
                return;
            }
            SharedConnection connection = connectionFor(uri);
            MpmSessionView view = new MpmSessionView(connection, listener);
            session = view;
            connection.addMpmView(view);
        }

        @Override
        public void close() {
            closed.set(true);
            MpmSessionView current = session;
            if (current != null) {
                current.close();
            }
        }
    }

    private final class SharedConnection {
        private final URI uri;
        private final Object lock = new Object();
        private final List<MpmSessionView> mpmViews = new ArrayList<>();
        private final List<TunnelAttachmentImpl> tunnelAttachments = new ArrayList<>();
        private final AtomicLong lastActivity = new AtomicLong();
        private volatile WebSocketSession physical;
        private CompletableFuture<Void> connecting;
        private int retainCount;
        private int nextSessionId;
        private volatile PriorityBlockingQueue<Outbound> outbound;
        private volatile Thread writerThread;
        private volatile long pendingPingSince;
        private final AtomicLong nextOutboundSequence = new AtomicLong();
        private static final Comparator<Outbound> OUTBOUND_ORDER = Comparator.comparingInt(Outbound::priority)
                .thenComparingLong(Outbound::sequence);

        private record Outbound(byte[] payload, boolean pingMessage, int priority, long sequence) {
            private static Outbound binary(byte[] payload, int priority, long sequence) {
                return new Outbound(payload, false, priority, sequence);
            }

            private static Outbound ping(long sequence) {
                return new Outbound(null, true, 1, sequence);
            }
        }

        private SharedConnection(URI uri) {
            this.uri = uri;
        }

        private void addMpmView(MpmSessionView view) {
            boolean open;
            WebSocketSession current;
            synchronized (lock) {
                mpmViews.add(view);
                current = physical;
                open = isOpenLocked();
            }
            if (open) {
                notifyMpmOpen(view);
            } else {
                ensureConnectAsync();
            }
        }

        private void addTunnelAttachment(TunnelAttachmentImpl attachment) {
            boolean open;
            synchronized (lock) {
                tunnelAttachments.add(attachment);
                open = isOpenLocked();
            }
            if (open) {
                notifyTunnelOpen(attachment);
            } else {
                ensureConnectAsync();
            }
        }

        private void detachMpmView(MpmSessionView view) {
            boolean unused;
            synchronized (lock) {
                mpmViews.remove(view);
                unused = isUnusedLocked();
            }
            if (unused) {
                closeIfUnused();
            }
        }

        private void detachTunnelAttachment(TunnelAttachmentImpl attachment) {
            boolean unused;
            synchronized (lock) {
                tunnelAttachments.remove(attachment);
                unused = isUnusedLocked();
            }
            if (unused) {
                closeIfUnused();
            }
        }

        private boolean isUnusedLocked() {
            return retainCount <= 0 && mpmViews.isEmpty() && tunnelAttachments.isEmpty();
        }

        private void closeIfUnused() {
            boolean close;
            synchronized (lock) {
                close = isUnusedLocked();
            }
            if (close) {
                closeQuietly("no listener left");
                connections.remove(uri, this);
            }
        }

        private void release() {
            synchronized (lock) {
                if (retainCount > 0) {
                    retainCount--;
                }
            }
            closeIfUnused();
        }

        private boolean isOpenLocked() {
            WebSocketSession session = physical;
            return session != null && session.isOpen();
        }

        private boolean isOpen() {
            synchronized (lock) {
                return isOpenLocked();
            }
        }

        private boolean awaitOpen(long timeoutMs) throws InterruptedException {
            long deadline = System.currentTimeMillis() + Math.max(0, timeoutMs);
            synchronized (lock) {
                while (!isOpenLocked()) {
                    long remaining = deadline - System.currentTimeMillis();
                    if (remaining <= 0) {
                        return false;
                    }
                    lock.wait(Math.min(remaining, 100));
                }
                return true;
            }
        }

        private void ensureConnectAsync() {
            synchronized (lock) {
                if (isOpenLocked() || connecting != null || !running.get()) {
                    return;
                }
                connecting = new CompletableFuture<>();
            }
            startConnect();
        }

        private void startConnect() {
            try {
                WebSocketContainer container = ContainerProvider.getWebSocketContainer();
                container.setDefaultMaxBinaryMessageBufferSize(MAX_BINARY_MESSAGE_SIZE);
                container.setDefaultMaxTextMessageBufferSize(MAX_TEXT_MESSAGE_SIZE);
                StandardWebSocketClient client = new StandardWebSocketClient(container);
                AbstractWebSocketHandler handler = new AbstractWebSocketHandler() {
                    @Override
                    public void afterConnectionEstablished(WebSocketSession session) {
                        onPhysicalOpen(uri, session);
                    }

                    @Override
                    protected void handleBinaryMessage(WebSocketSession session, BinaryMessage message) {
                        ByteBuffer payload = message.getPayload();
                        byte[] bytes = new byte[payload.remaining()];
                        payload.get(bytes);
                        onPhysicalBinary(uri, session, bytes);
                    }

                    @Override
                    protected void handlePongMessage(WebSocketSession session, PongMessage message) {
                        synchronized (lock) {
                            if (physical == session) {
                                lastActivity.set(System.currentTimeMillis());
                                pendingPingSince = 0;
                            }
                        }
                    }

                    @Override
                    public void handleTransportError(WebSocketSession session, Throwable exception) {
                        onPhysicalFailure(uri, session, exception);
                    }

                    @Override
                    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
                        onPhysicalFailure(uri, session, null);
                    }
                };
                log.info("Opening MPM WebSocket connection to {}", uri);
                CompletableFuture<WebSocketSession> future = client.execute(handler, new WebSocketHttpHeaders(), uri);
                future.whenComplete((session, error) -> {
                    if (error != null) {
                        onConnectFailed(uri, error);
                    }
                });
            } catch (RuntimeException e) {
                onConnectFailed(uri, e);
            }
        }

        private void onPhysicalOpen(URI connectionUri, WebSocketSession session) {
            boolean unused;
            List<MpmSessionView> views;
            List<TunnelAttachmentImpl> tunnels;
            PriorityBlockingQueue<Outbound> queue = null;
            synchronized (lock) {
                if (!uri.equals(connectionUri)) {
                    return;
                }
                connecting = null;
                unused = isUnusedLocked();
                if (unused) {
                    physical = null;
                    views = List.of();
                    tunnels = List.of();
                } else {
                    physical = session;
                    lastActivity.set(System.currentTimeMillis());
                    pendingPingSince = 0;
                    queue = new PriorityBlockingQueue<>(64, OUTBOUND_ORDER);
                    outbound = queue;
                    views = List.copyOf(mpmViews);
                    tunnels = List.copyOf(tunnelAttachments);
                }
                lock.notifyAll();
            }
            if (unused) {
                closeSessionQuietly(session);
                return;
            }
            BlockingQueue<Outbound> writerQueue = queue;
            writerThread = Thread.ofVirtual()
                    .name("mpm-ws-client-writer")
                    .start(() -> writerLoop(session, writerQueue));
            log.info("MPM WebSocket connected to {} ({} MIDI view(s), {} tunnel listener(s))",
                    uri, views.size(), tunnels.size());
            for (MpmSessionView view : views) {
                notifyMpmOpen(view);
            }
            for (TunnelAttachmentImpl tunnel : tunnels) {
                notifyTunnelOpen(tunnel);
            }
        }

        private void onConnectFailed(URI connectionUri, Throwable error) {
            List<MpmSessionView> views;
            List<TunnelAttachmentImpl> tunnels;
            synchronized (lock) {
                if (!uri.equals(connectionUri)) {
                    return;
                }
                connecting = null;
                views = List.copyOf(mpmViews);
                mpmViews.clear();
                tunnels = List.copyOf(tunnelAttachments);
                lock.notifyAll();
            }
            String message = error == null ? "unknown error" : error.getMessage();
            log.debug("Unable to connect MPM WebSocket to {}: {}", uri, message);
            for (MpmSessionView view : views) {
                view.detached = true;
                notifyMpmError(view, error == null ? new IOException("WebSocket connection failed") : error);
            }
            for (TunnelAttachmentImpl tunnel : tunnels) {
                notifyTunnelClosed(tunnel, "connect failed: " + message);
            }
        }

        private void onPhysicalBinary(URI connectionUri, WebSocketSession session, byte[] bytes) {
            List<MpmSessionView> views;
            List<TunnelAttachmentImpl> tunnels;
            synchronized (lock) {
                if (physical != session) {
                    return;
                }
                lastActivity.set(System.currentTimeMillis());
                pendingPingSince = 0;
                if (TunnelFrameCodec.isTunnelFrame(bytes)) {
                    views = List.of();
                    tunnels = List.copyOf(tunnelAttachments);
                } else {
                    views = List.copyOf(mpmViews);
                    tunnels = List.of();
                }
            }
            for (TunnelAttachmentImpl tunnel : tunnels) {
                notifyTunnelBinary(tunnel, bytes);
            }
            for (MpmSessionView view : views) {
                notifyMpmBinary(view, bytes);
            }
        }

        private void onPhysicalFailure(URI connectionUri, WebSocketSession session, Throwable error) {
            List<MpmSessionView> views;
            List<TunnelAttachmentImpl> tunnels;
            BlockingQueue<Outbound> queue;
            Thread writer;
            synchronized (lock) {
                if (physical != session) {
                    return;
                }
                physical = null;
                connecting = null;
                pendingPingSince = 0;
                views = List.copyOf(mpmViews);
                mpmViews.clear();
                tunnels = List.copyOf(tunnelAttachments);
                queue = outbound;
                outbound = null;
                writer = writerThread;
                writerThread = null;
                lock.notifyAll();
            }
            if (writer != null) {
                writer.interrupt();
            }
            if (queue != null) {
                queue.clear();
            }
            String message = error == null ? "WebSocket closed" : String.valueOf(error.getMessage());
            if (error != null) {
                log.debug("MPM WebSocket error on {}: {}", uri, message);
            } else {
                log.info("MPM WebSocket closed on {}", uri);
            }
            for (MpmSessionView view : views) {
                view.detached = true;
                if (error != null) {
                    notifyMpmError(view, error);
                }
                notifyMpmClose(view);
            }
            for (TunnelAttachmentImpl tunnel : tunnels) {
                notifyTunnelClosed(tunnel, message);
            }
            Thread.ofVirtual()
                    .name("mpm-ws-client-close")
                    .start(() -> closeSessionQuietly(session));
        }

        private void writerLoop(WebSocketSession session, BlockingQueue<Outbound> queue) {
            try {
                while (physical == session && !Thread.currentThread()
                        .isInterrupted()) {
                    Outbound message = queue.take();
                    if (physical != session) {
                        return;
                    }
                    try {
                        synchronized (session) {
                            if (message.pingMessage()) {
                                session.sendMessage(new PingMessage());
                            } else {
                                session.sendMessage(new BinaryMessage(ByteBuffer.wrap(message.payload())));
                            }
                        }
                        long now = System.currentTimeMillis();
                        lastActivity.set(now);
                        if (message.pingMessage()) {
                            log.debug("Sent idle WebSocket ping to {}", uri);
                        }
                    } catch (IOException | RuntimeException e) {
                        onPhysicalFailure(uri, session, e);
                        return;
                    }
                }
            } catch (InterruptedException e) {
                Thread.currentThread()
                        .interrupt();
            }
        }

        private boolean send(byte[] payload) {
            WebSocketSession session;
            PriorityBlockingQueue<Outbound> queue;
            synchronized (lock) {
                session = physical;
                queue = outbound;
                if (session == null || !session.isOpen() || queue == null) {
                    return false;
                }
            }
            int priority = TunnelFrameCodec.isHighPriorityFrame(payload) ? 0 : 1;
            Outbound message = Outbound.binary(payload, priority, nextOutboundSequence.getAndIncrement());
            synchronized (queue) {
                if (queue.size() >= MAX_OUTBOUND_MESSAGES) {
                    onPhysicalFailure(uri, session, new IOException("WebSocket send queue full"));
                    return false;
                }
                queue.offer(message);
            }
            return true;
        }

        private void tick(long now) {
            boolean shouldConnect;
            WebSocketSession timedOutSession = null;
            boolean sendPing = false;
            synchronized (lock) {
                WebSocketSession session = physical;
                boolean open = isOpenLocked();
                shouldConnect = !open && connecting == null && !tunnelAttachments.isEmpty() && running.get();
                if (open) {
                    if (pendingPingSince != 0) {
                        if (now - pendingPingSince > PONG_TIMEOUT_MS) {
                            timedOutSession = session;
                        }
                    } else if (now - lastActivity.get() > IDLE_PING_MS) {
                        pendingPingSince = now;
                        sendPing = true;
                    }
                }
            }
            if (timedOutSession != null) {
                log.warn("MPM WebSocket {} did not answer the keepalive ping in {} ms, closing it",
                        uri, PONG_TIMEOUT_MS);
                onPhysicalFailure(uri, timedOutSession, new IOException("WebSocket ping timeout"));
                return;
            }
            if (sendPing) {
                PriorityBlockingQueue<Outbound> queue;
                synchronized (lock) {
                    queue = outbound;
                }
                if (queue != null) {
                    boolean queued;
                    synchronized (queue) {
                        if (queue.size() >= MAX_OUTBOUND_MESSAGES) {
                            queued = false;
                        } else {
                            queued = queue.offer(Outbound.ping(nextOutboundSequence.getAndIncrement()));
                        }
                    }
                    if (!queued) {
                        WebSocketSession session;
                        synchronized (lock) {
                            session = physical;
                        }
                        if (session != null) {
                            onPhysicalFailure(uri, session, new IOException("WebSocket send queue full"));
                        }
                    }
                }
            }
            if (shouldConnect) {
                ensureConnectAsync();
            }
        }

        private void closeQuietly(String reason) {
            WebSocketSession session;
            List<MpmSessionView> views;
            List<TunnelAttachmentImpl> tunnels;
            BlockingQueue<Outbound> queue;
            Thread writer;
            synchronized (lock) {
                session = physical;
                physical = null;
                connecting = null;
                pendingPingSince = 0;
                views = List.copyOf(mpmViews);
                mpmViews.clear();
                tunnels = List.copyOf(tunnelAttachments);
                queue = outbound;
                outbound = null;
                writer = writerThread;
                writerThread = null;
                lock.notifyAll();
            }
            if (writer != null) {
                writer.interrupt();
            }
            if (queue != null) {
                queue.clear();
            }
            for (MpmSessionView view : views) {
                view.detached = true;
                notifyMpmClose(view);
            }
            for (TunnelAttachmentImpl tunnel : tunnels) {
                notifyTunnelClosed(tunnel, reason);
            }
            closeSessionQuietly(session);
        }

        private void closeSessionQuietly(WebSocketSession session) {
            if (session == null) {
                return;
            }
            try {
                if (session.isOpen()) {
                    session.close(CloseStatus.NORMAL);
                }
            } catch (IOException | RuntimeException e) {
                log.debug("Error closing MPM WebSocket {}: {}", uri, e.getMessage());
            }
        }

        private void notifyMpmOpen(MpmSessionView view) {
            if (view.detached) {
                return;
            }
            try {
                view.listener.onOpen(view);
            } catch (RuntimeException e) {
                log.warn("MPM WebSocket open listener failed: {}", e.getMessage());
            }
        }

        private void notifyMpmBinary(MpmSessionView view, byte[] bytes) {
            if (view.detached) {
                return;
            }
            try {
                view.listener.onBinary(view, bytes);
            } catch (RuntimeException e) {
                log.warn("MPM WebSocket binary listener failed: {}", e.getMessage());
            }
        }

        private void notifyMpmClose(MpmSessionView view) {
            try {
                view.listener.onClose(view);
            } catch (RuntimeException e) {
                log.warn("MPM WebSocket close listener failed: {}", e.getMessage());
            }
        }

        private void notifyMpmError(MpmSessionView view, Throwable error) {
            try {
                view.listener.onError(view, error);
            } catch (RuntimeException e) {
                log.warn("MPM WebSocket error listener failed: {}", e.getMessage());
            }
        }

        private void notifyTunnelOpen(TunnelAttachmentImpl attachment) {
            if (attachment.detached.get()) {
                return;
            }
            try {
                attachment.listener.onTunnelOpen(attachment);
            } catch (RuntimeException e) {
                log.warn("Tunnel open listener failed: {}", e.getMessage());
            }
        }

        private void notifyTunnelBinary(TunnelAttachmentImpl attachment, byte[] bytes) {
            if (attachment.detached.get()) {
                return;
            }
            try {
                attachment.listener.onTunnelBinary(bytes);
            } catch (RuntimeException e) {
                log.warn("Tunnel binary listener failed: {}", e.getMessage());
            }
        }

        private void notifyTunnelClosed(TunnelAttachmentImpl attachment, String reason) {
            if (attachment.detached.get()) {
                return;
            }
            try {
                attachment.listener.onTunnelClosed(reason);
            } catch (RuntimeException e) {
                log.warn("Tunnel close listener failed: {}", e.getMessage());
            }
        }
    }

    private final class MpmSessionView implements MidiWebSocketSession {
        private final SharedConnection connection;
        private final MidiWebSocketListener listener;
        private final String id;
        private final AtomicBoolean closed = new AtomicBoolean(false);
        private volatile boolean detached;

        private MpmSessionView(SharedConnection connection, MidiWebSocketListener listener) {
            this.connection = connection;
            this.listener = listener;
            int sessionId;
            synchronized (connection.lock) {
                sessionId = ++connection.nextSessionId;
            }
            this.id = connection.uri + "#" + sessionId;
        }

        @Override
        public String id() {
            return id;
        }

        @Override
        public SocketAddress remoteAddress() {
            WebSocketSession session = connection.physical;
            return session == null ? null : session.getRemoteAddress();
        }

        @Override
        public boolean isOpen() {
            return !closed.get() && !detached && connection.isOpen();
        }

        @Override
        public void sendBinary(byte[] payload) {
            if (!isOpen()) {
                return;
            }
            if (!connection.send(payload)) {
                throw new IllegalStateException("Unable to send WebSocket message on " + id);
            }
        }

        @Override
        public void close() {
            if (!closed.compareAndSet(false, true)) {
                return;
            }
            connection.detachMpmView(this);
        }
    }

    private final class TunnelAttachmentImpl implements TunnelAttachment {
        private final SharedConnection connection;
        private final TunnelFrameListener listener;
        private final AtomicBoolean detached = new AtomicBoolean(false);

        private TunnelAttachmentImpl(SharedConnection connection, TunnelFrameListener listener) {
            this.connection = connection;
            this.listener = listener;
        }

        @Override
        public boolean isOpen() {
            return !detached.get() && connection.isOpen();
        }

        @Override
        public boolean send(byte[] payload) {
            if (detached.get()) {
                return false;
            }
            return connection.send(payload);
        }

        @Override
        public boolean awaitOpen(long timeoutMs) throws InterruptedException {
            return !detached.get() && connection.awaitOpen(timeoutMs);
        }

        @Override
        public void detach() {
            if (detached.compareAndSet(false, true)) {
                connection.detachTunnelAttachment(this);
            }
        }
    }
}
