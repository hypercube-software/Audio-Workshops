package com.hypercube.workshop.midiworkshop.api.ports.remote.websocket;

/**
 * Lifecycle of a server-side WebSocket listener. The concrete adapter owns the network endpoint
 * or maps the listener onto an existing web server.
 */
public interface MidiWebSocketServer extends AutoCloseable {
    /**
     * Enable the endpoint. The port is only meaningful for standalone listeners; an adapter
     * mapped onto an existing HTTP server may ignore it.
     */
    void start(int port);

    void stop();

    @Override
    default void close() {
        stop();
    }
}
