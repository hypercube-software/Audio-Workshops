package com.hypercube.workshop.midiworkshop.api.ports.remote.server;

import com.hypercube.workshop.midiworkshop.api.ports.remote.msg.NetworkMessage;
import com.hypercube.workshop.midiworkshop.api.ports.remote.websocket.MidiWebSocketSession;
import lombok.extern.slf4j.Slf4j;

import java.net.SocketAddress;

/**
 * Adapts a {@link MidiWebSocketSession} to the server {@link NetworkConnection} contract.
 * <p>One instance carries every device session opened on the WebSocket; writes are serialized
 * here so the WebSocket adapter does not need to care about concurrent senders.</p>
 */
@Slf4j
public class WebSocketConnection implements NetworkConnection {
    private final MidiWebSocketSession session;

    public WebSocketConnection(MidiWebSocketSession session) {
        this.session = session;
    }

    public MidiWebSocketSession getSession() {
        return session;
    }

    @Override
    public SocketAddress remoteAddress() {
        return session.remoteAddress();
    }

    @Override
    public boolean isOpen() {
        return session.isOpen();
    }

    @Override
    public void send(NetworkMessage message) {
        if (!session.isOpen()) {
            return;
        }
        try {
            synchronized (this) {
                session.sendBinary(message.serialize());
            }
        } catch (RuntimeException e) {
            log.warn("Unable to send {} over WebSocket {}: {}", message.getType(), session.id(), e.getMessage());
        }
    }

    @Override
    public void close() {
        session.close();
    }
}
