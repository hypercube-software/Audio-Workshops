package com.hypercube.mpm.app.websocket;

import com.hypercube.mpm.sonobus.tunnel.protocol.TunnelFrameCodec;
import com.hypercube.workshop.midiworkshop.api.ports.remote.websocket.MidiWebSocketSession;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.socket.BinaryMessage;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.WebSocketSession;

import java.io.IOException;
import java.net.SocketAddress;
import java.nio.ByteBuffer;
import java.util.Comparator;
import java.util.concurrent.PriorityBlockingQueue;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Adapter of a Spring {@link WebSocketSession} to the API {@link MidiWebSocketSession} SPI.
 * <p>Outgoing binary frames are queued and written by a dedicated virtual thread, so a slow or
 * dead client can never block a MIDI listener or a tunnel thread inside a WebSocket write. A
 * bounded queue protects the server memory; when it is full the session is closed.</p>
 * <p>Audio/chat tunnel datagrams ({@code PEER_*}, {@code UDP_CTRL}) are queued with a higher
 * priority than MPM messages and tunnel TCP chunks, while keeping FIFO order within each
 * priority class. {@link #close()} flushes already queued frames before closing the physical
 * WebSocket; {@link #closeNow()} aborts the session immediately.</p>
 */
@Slf4j
public class SpringWebSocketSession implements MidiWebSocketSession {
    private static final int MAX_QUEUED_MESSAGES = 4096;
    private static final byte[] CLOSE_MARKER = new byte[0];
    private static final int PRIORITY_AUDIO = 0;
    private static final int PRIORITY_NORMAL = 1;
    private static final int PRIORITY_CLOSE = 2;
    private static final Comparator<Outbound> ORDER = Comparator.comparingInt(Outbound::priority)
            .thenComparingLong(Outbound::sequence);

    private record Outbound(byte[] payload, int priority, boolean closeMarker, long sequence) {
    }

    private final WebSocketSession session;
    private final PriorityBlockingQueue<Outbound> outbound = new PriorityBlockingQueue<>(64, ORDER);
    private final AtomicInteger queuedMessages = new AtomicInteger();
    private final AtomicLong nextSequence = new AtomicLong();
    private final AtomicBoolean closing = new AtomicBoolean(false);
    private final Thread writerThread;
    private volatile long lastWriteNanos = System.nanoTime();

    public SpringWebSocketSession(WebSocketSession session) {
        this.session = session;
        this.writerThread = Thread.ofVirtual()
                .name("mpm-ws-writer-" + session.getId())
                .start(this::writerLoop);
    }

    WebSocketSession getSpringSession() {
        return session;
    }

    /**
     * Timestamp of the last successful physical write on this session.
     */
    public long getLastWriteNanos() {
        return lastWriteNanos;
    }

    @Override
    public String id() {
        return session.getId();
    }

    @Override
    public SocketAddress remoteAddress() {
        return session.getRemoteAddress();
    }

    @Override
    public boolean isOpen() {
        return !closing.get() && session.isOpen();
    }

    @Override
    public void sendBinary(byte[] payload) {
        if (!isOpen()) {
            return;
        }
        int priority = TunnelFrameCodec.isHighPriorityFrame(payload) ? PRIORITY_AUDIO : PRIORITY_NORMAL;
        if (!enqueue(new Outbound(payload, priority, false, nextSequence.getAndIncrement()))) {
            log.warn("WebSocket send queue full on {}, closing the session", id());
            closeNow();
            throw new IllegalStateException("WebSocket send queue full on " + id());
        }
    }

    private boolean enqueue(Outbound message) {
        synchronized (outbound) {
            if (queuedMessages.get() >= MAX_QUEUED_MESSAGES) {
                return false;
            }
            queuedMessages.incrementAndGet();
            outbound.offer(message);
            return true;
        }
    }

    private void writerLoop() {
        try {
            while (true) {
                Outbound message = outbound.take();
                queuedMessages.decrementAndGet();
                if (message.closeMarker()) {
                    closePhysical();
                    return;
                }
                try {
                    session.sendMessage(new BinaryMessage(ByteBuffer.wrap(message.payload())));
                    lastWriteNanos = System.nanoTime();
                } catch (IOException | RuntimeException e) {
                    log.debug("Unable to write WebSocket message on {}: {}", id(), e.getMessage());
                    closePhysical();
                    return;
                }
            }
        } catch (InterruptedException e) {
            Thread.currentThread()
                    .interrupt();
            closePhysical();
        }
    }

    /**
     * Gracefully flush the queued frames, then close the physical WebSocket.
     */
    @Override
    public void close() {
        if (!closing.compareAndSet(false, true)) {
            return;
        }
        if (!enqueue(new Outbound(CLOSE_MARKER, PRIORITY_CLOSE, true, nextSequence.getAndIncrement()))) {
            abort();
        }
    }

    /**
     * Abort the session immediately: drop queued frames, interrupt the writer and close the
     * physical WebSocket.
     */
    public void closeNow() {
        if (closing.compareAndSet(false, true)) {
            abort();
        }
    }

    private void abort() {
        synchronized (outbound) {
            outbound.clear();
            queuedMessages.set(0);
        }
        writerThread.interrupt();
        closePhysical();
    }

    private void closePhysical() {
        try {
            if (session.isOpen()) {
                session.close(CloseStatus.NORMAL);
            }
        } catch (IOException | RuntimeException e) {
            log.debug("Error closing WebSocket session {}", id(), e);
        }
    }
}
