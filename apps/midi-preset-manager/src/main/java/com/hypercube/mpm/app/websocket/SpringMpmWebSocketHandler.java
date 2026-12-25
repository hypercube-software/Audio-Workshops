package com.hypercube.mpm.app.websocket;

import com.hypercube.mpm.sonobus.tunnel.protocol.TunnelFrameCodec;
import com.hypercube.workshop.midiworkshop.api.ports.remote.websocket.MidiWebSocketListener;
import com.hypercube.workshop.midiworkshop.api.ports.remote.websocket.MidiWebSocketSession;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.BinaryMessage;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.AbstractWebSocketHandler;

import java.nio.ByteBuffer;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Spring WebSocket handler mapped on {@code /mpm}. It multiplexes the MPM protocol and the optional
 * SonoBus tunnel on the same WebSocket endpoint: tunnel frames are recognized by their {@code ST}
 * magic, every other binary frame is handed to the MPM {@link MidiWebSocketListener}.
 */
@Slf4j
@Component
public class SpringMpmWebSocketHandler extends AbstractWebSocketHandler {
    private static final int MAX_BINARY_MESSAGE_SIZE = 1024 * 1024;
    private static final int MAX_TEXT_MESSAGE_SIZE = 64 * 1024;

    private final Map<String, SpringWebSocketSession> sessions = new ConcurrentHashMap<>();
    private volatile MidiWebSocketListener listener;
    private volatile TunnelWebSocketListener tunnelListener;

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

    public void attachTunnel(TunnelWebSocketListener tunnelListener) {
        this.tunnelListener = tunnelListener;
    }

    public void detachTunnel() {
        tunnelListener = null;
    }

    @Override
    public void afterConnectionEstablished(WebSocketSession session) throws Exception {
        MidiWebSocketListener current = listener;
        TunnelWebSocketListener tunnel = tunnelListener;
        if (current == null && tunnel == null) {
            session.close(CloseStatus.NOT_ACCEPTABLE.withReason("MPM WebSocket endpoint is disabled"));
            return;
        }
        applyMessageSizeLimits(session);
        SpringWebSocketSession wrapper = new SpringWebSocketSession(session);
        sessions.put(session.getId(), wrapper);
        if (current != null) {
            current.onOpen(wrapper);
        }
        if (tunnel != null) {
            tunnel.onOpen(wrapper);
        }
    }

    private void applyMessageSizeLimits(WebSocketSession session) {
        try {
            session.setBinaryMessageSizeLimit(MAX_BINARY_MESSAGE_SIZE);
            session.setTextMessageSizeLimit(MAX_TEXT_MESSAGE_SIZE);
        } catch (RuntimeException e) {
            log.debug("Unable to raise WebSocket message size limits on {}: {}", session.getId(), e.getMessage());
        }
    }

    @Override
    protected void handleBinaryMessage(WebSocketSession session, BinaryMessage message) {
        SpringWebSocketSession wrapper = sessions.get(session.getId());
        if (wrapper == null) {
            return;
        }
        ByteBuffer payload = message.getPayload();
        byte[] bytes = new byte[payload.remaining()];
        payload.get(bytes);
        if (TunnelFrameCodec.isTunnelFrame(bytes)) {
            TunnelWebSocketListener tunnel = tunnelListener;
            if (tunnel != null) {
                tunnel.onBinary(wrapper, bytes);
            } else {
                log.debug("Ignoring SonoBus tunnel frame on {}: tunnel not enabled", session.getId());
            }
            return;
        }
        MidiWebSocketListener current = listener;
        if (current != null) {
            current.onBinary(wrapper, bytes);
        }
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) throws Exception {
        // MPM and the tunnel only speak binary frames.
        session.close(CloseStatus.NOT_ACCEPTABLE.withReason("Binary messages only"));
    }

    @Override
    public void handleTransportError(WebSocketSession session, Throwable exception) {
        MidiWebSocketListener current = listener;
        TunnelWebSocketListener tunnel = tunnelListener;
        SpringWebSocketSession wrapper = sessions.get(session.getId());
        if (wrapper == null) {
            return;
        }
        if (current != null) {
            current.onError(wrapper, exception);
        }
        if (tunnel != null) {
            tunnel.onError(wrapper, exception);
        }
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        MidiWebSocketListener current = listener;
        TunnelWebSocketListener tunnel = tunnelListener;
        SpringWebSocketSession wrapper = sessions.remove(session.getId());
        if (wrapper == null) {
            return;
        }
        if (current != null) {
            current.onClose(wrapper);
        }
        if (tunnel != null) {
            tunnel.onClose(wrapper);
        }
    }
}
