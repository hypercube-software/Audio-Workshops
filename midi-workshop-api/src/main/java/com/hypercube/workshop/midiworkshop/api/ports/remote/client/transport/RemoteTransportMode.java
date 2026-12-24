package com.hypercube.workshop.midiworkshop.api.ports.remote.client.transport;

/**
 * Client transport selected for remote MIDI devices.
 */
public enum RemoteTransportMode {
    /**
     * Direct TCP+UDP sockets (historical mode, lowest latency, exposes the server IP).
     */
    DIRECT,
    /**
     * Reliable WebSocket only, multiplexed per MPM server (no UDP).
     */
    WEBSOCKET
}
