package com.hypercube.mpm.app.websocket;

import com.hypercube.workshop.midiworkshop.api.ports.remote.websocket.MidiWebSocketListener;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.BinaryMessage;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.AbstractWebSocketHandler;

import java.io.IOException;
import java.net.URI;
import java.nio.ByteBuffer;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Spring WebSocket handler mapped on {@code /mpm}. It only translates Spring callbacks into the
 * transport-neutral {@link MidiWebSocketListener} contract of the API; the protocol itself is
 * handled by {@code WebSocketNetworkServer}.
 */
@Slf4j
@Component
public class SpringMpmWebSocketHandler extends AbstractWebSocketHandler {
    private final Map<String, SpringWebSocketSession> sessions = new ConcurrentHashMap<>();
    private volatile MidiWebSocketListener listener;

    public void attach(MidiWebSocketListener listener) {
        this.listener = listener;
    }

    public void detach() {
        listener = null;
        for (SpringWebSocketSession session : Map.copyOf(sessions).values()) {
            session.close();
        }
        sessions.clear();
    }

    public boolean isAttached() {
        return listener != null;
    }

    @Override
    public void afterConnectionEstablished(WebSocketSession session) throws Exception {
        MidiWebSocketListener current = listener;
        if (current == null) {
            session.close(CloseStatus.NOT_ACCEPTABLE.withReason("MPM WebSocket endpoint is disabled"));
            return;
        }
        SpringWebSocketSession wrapper = new SpringWebSocketSession(session);
        sessions.put(session.getId(), wrapper);
        current.onOpen(wrapper);
    }

    @Override
    protected void handleBinaryMessage(WebSocketSession session, BinaryMessage message) {
        MidiWebSocketListener current = listener;
        SpringWebSocketSession wrapper = sessions.get(session.getId());
        if (current == null || wrapper == null) {
            return;
        }
        ByteBuffer payload = message.getPayload();
        byte[] bytes = new byte[payload.remaining()];
        payload.get(bytes);
        current.onBinary(wrapper, bytes);
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) throws Exception {
        // MPM only speaks binary frames.
        session.close(CloseStatus.NOT_ACCEPTABLE.withReason("Binary messages only"));
    }

    @Override
    public void handleTransportError(WebSocketSession session, Throwable exception) {
        MidiWebSocketListener current = listener;
        SpringWebSocketSession wrapper = sessions.get(session.getId());
        if (current != null && wrapper != null) {
            current.onError(wrapper, exception);
        }
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        MidiWebSocketListener current = listener;
        SpringWebSocketSession wrapper = sessions.remove(session.getId());
        if (current != null && wrapper != null) {
            current.onClose(wrapper);
        }
    }
}
