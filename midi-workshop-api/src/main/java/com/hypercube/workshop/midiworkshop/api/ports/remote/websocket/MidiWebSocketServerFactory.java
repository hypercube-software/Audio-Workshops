package com.hypercube.workshop.midiworkshop.api.ports.remote.websocket;

/**
 * Factory provided by the host application for the server-side WebSocket implementation.
 */
public interface MidiWebSocketServerFactory {
    MidiWebSocketServer create(MidiWebSocketListener listener);
}
