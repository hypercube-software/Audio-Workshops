package com.hypercube.workshop.midiworkshop.api.ports.remote.websocket;

import java.net.SocketAddress;

/**
 * Transport-neutral view of one WebSocket connection. Implementations wrap the WebSocket API of
 * the host application (Spring WebSocket in MPM, a test fake, another adapter later).
 */
public interface MidiWebSocketSession {
    /**
     * @return identifier of the WebSocket session for logs
     */
    String id();

    /**
     * @return remote address, or {@code null} when unknown
     */
    SocketAddress remoteAddress();

    /**
     * @return true while the session is open
     */
    boolean isOpen();

    /**
     * Send one binary WebSocket message. Implementations preserve message boundaries.
     */
    void sendBinary(byte[] payload);

    /**
     * Close the session. Must be idempotent.
     */
    void close();
}
