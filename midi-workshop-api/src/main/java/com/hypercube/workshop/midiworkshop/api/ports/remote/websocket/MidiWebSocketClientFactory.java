package com.hypercube.workshop.midiworkshop.api.ports.remote.websocket;

/**
 * Factory provided by the host application for the client-side WebSocket implementation.
 */
public interface MidiWebSocketClientFactory {
    MidiWebSocketClient create();
}
