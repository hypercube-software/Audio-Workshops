package com.hypercube.workshop.midiworkshop.api.ports.remote.server;

import com.hypercube.workshop.midiworkshop.api.ports.remote.msg.NetworkMessage;

import java.net.SocketAddress;

/**
 * Physical connection used by the remote MIDI server to reach a client.
 * <p>A direct TCP connection carries a single device session. A WebSocket connection can carry
 * several sessions, one per {@code networkId}; the server protocol layer is responsible for the
 * multiplexing.</p>
 */
public interface NetworkConnection {
    /**
     * @return remote address for logs, or {@code null} when unknown
     */
    SocketAddress remoteAddress();

    /**
     * @return true while the underlying transport is open
     */
    boolean isOpen();

    /**
     * Send one protocol message. Implementations must serialize concurrent calls and preserve the
     * order of calls made by the protocol layer.
     */
    void send(NetworkMessage message);

    /**
     * Close the underlying transport. Must be idempotent.
     */
    void close();
}
