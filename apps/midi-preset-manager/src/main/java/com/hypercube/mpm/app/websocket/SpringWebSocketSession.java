package com.hypercube.mpm.app.websocket;

import com.hypercube.workshop.midiworkshop.api.ports.remote.websocket.MidiWebSocketSession;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.socket.BinaryMessage;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.WebSocketSession;

import java.io.IOException;
import java.net.SocketAddress;
import java.nio.ByteBuffer;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Adapter of a Spring {@link WebSocketSession} to the API {@link MidiWebSocketSession} SPI.
 * <p>Outgoing binary frames are queued and written by a dedicated virtual thread, so a slow or
 * dead client can never block a MIDI listener or a tunnel thread inside a WebSocket write. A
 * bounded queue protects the server memory; when it is full the session is closed.</p>
 * <p>{@link #close()} is graceful: already queued frames (for example a {@code CLOSE_SESSION}
 * message) are flushed before the physical WebSocket is closed. {@link #closeNow()} aborts the
 * session immediately, which is used for dead clients detected by the tunnel heartbeat.</p>
 */
@Slf4j
public class SpringWebSocketSession implements MidiWebSocketSession {
    private static final int MAX_QUEUED_MESSAGES = 4096;
    private static final byte[] CLOSE_MARKER = new byte[0];

    private final WebSocketSession session;
    private final BlockingQueue<byte[]> outbound = new LinkedBlockingQueue<>(MAX_QUEUED_MESSAGES);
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
        if (!outbound.offer(payload)) {
            log.warn("WebSocket send queue full on {}, closing the session", id());
            closeNow();
            throw new IllegalStateException("WebSocket send queue full on " + id());
        }
    }

    private void writerLoop() {
        try {
            while (true) {
                byte[] payload = outbound.take();
                if (payload == CLOSE_MARKER) {
                    closePhysical();
                    return;
                }
                try {
                    session.sendMessage(new BinaryMessage(ByteBuffer.wrap(payload)));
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
        if (!outbound.offer(CLOSE_MARKER)) {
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
        outbound.clear();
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
