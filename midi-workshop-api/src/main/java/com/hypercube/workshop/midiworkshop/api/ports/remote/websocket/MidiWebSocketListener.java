package com.hypercube.workshop.midiworkshop.api.ports.remote.websocket;

/**
 * Callbacks delivered by a WebSocket adapter. Callbacks must not block: the protocol layer only
 * enqueues work or writes a short frame.
 */
public interface MidiWebSocketListener {
    void onOpen(MidiWebSocketSession session);

    void onBinary(MidiWebSocketSession session, byte[] payload);

    void onClose(MidiWebSocketSession session);

    void onError(MidiWebSocketSession session, Throwable error);
}
