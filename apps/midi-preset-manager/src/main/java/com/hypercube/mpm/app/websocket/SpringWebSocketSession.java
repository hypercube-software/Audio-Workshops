package com.hypercube.mpm.app.websocket;

import com.hypercube.workshop.midiworkshop.api.ports.remote.websocket.MidiWebSocketSession;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.socket.BinaryMessage;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.WebSocketSession;

import java.io.IOException;
import java.net.SocketAddress;
import java.nio.ByteBuffer;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Adapter of a Spring {@link WebSocketSession} to the API {@link MidiWebSocketSession} SPI.
 */
@Slf4j
public class SpringWebSocketSession implements MidiWebSocketSession {
    private final WebSocketSession session;
    private final Object sendLock = new Object();
    private final AtomicBoolean closed = new AtomicBoolean(false);

    public SpringWebSocketSession(WebSocketSession session) {
        this.session = session;
    }

    WebSocketSession getSpringSession() {
        return session;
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
        return !closed.get() && session.isOpen();
    }

    @Override
    public void sendBinary(byte[] payload) {
        if (!isOpen()) {
            return;
        }
        try {
            synchronized (sendLock) {
                session.sendMessage(new BinaryMessage(ByteBuffer.wrap(payload)));
            }
        } catch (IOException | RuntimeException e) {
            throw new IllegalStateException("Unable to send WebSocket message on " + id() + ": " + e.getMessage(), e);
        }
    }

    @Override
    public void close() {
        if (!closed.compareAndSet(false, true)) {
            return;
        }
        try {
            if (session.isOpen()) {
                session.close(CloseStatus.NORMAL);
            }
        } catch (IOException | RuntimeException e) {
            log.debug("Error closing WebSocket session {}", id(), e);
        }
    }
}
