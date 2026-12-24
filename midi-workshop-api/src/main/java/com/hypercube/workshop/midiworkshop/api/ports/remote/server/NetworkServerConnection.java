package com.hypercube.workshop.midiworkshop.api.ports.remote.server;

import com.hypercube.workshop.midiworkshop.api.ports.remote.msg.NetworkMessage;

/**
 * Handle returned by {@link NetworkServer#openConnection(NetworkConnection)} for a transport
 * adapter (TCP thread, WebSocket endpoint, test fake).
 * <p>The handle feeds the server protocol engine with inbound messages and notifies it when the
 * physical connection is closed. The adapter does not need to know about sessions or
 * {@code networkId} ownership.</p>
 */
public interface NetworkServerConnection {
    /**
     * Process one message received from the client.
     */
    void receive(NetworkMessage message);

    /**
     * Release every session still attached to this connection. Idempotent.
     */
    void closed();
}
