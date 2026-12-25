package com.hypercube.mpm.app.websocket;

import com.hypercube.workshop.midiworkshop.api.ports.remote.websocket.MidiWebSocketSession;

/**
 * Server-side listener of the SonoBus tunnel channel multiplexed on the MPM WebSocket endpoint.
 */
public interface TunnelWebSocketListener {
    void onOpen(MidiWebSocketSession session);

    void onBinary(MidiWebSocketSession session, byte[] payload);

    void onClose(MidiWebSocketSession session);

    void onError(MidiWebSocketSession session, Throwable error);
}
