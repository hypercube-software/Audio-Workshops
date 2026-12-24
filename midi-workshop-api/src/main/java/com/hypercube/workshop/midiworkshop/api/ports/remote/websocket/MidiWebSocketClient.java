package com.hypercube.workshop.midiworkshop.api.ports.remote.websocket;

import java.net.URI;
import java.util.Map;

/**
 * Transport-neutral WebSocket client. One instance opens one connection.
 */
public interface MidiWebSocketClient {
    /**
     * Start the connection asynchronously. {@code listener.onOpen} is called once the connection
     * is established, then binary/close/error callbacks follow.
     */
    void connect(URI uri, Map<String, String> headers, MidiWebSocketListener listener);

    /**
     * Close the connection and cancel any pending connection attempt.
     */
    void close();
}
