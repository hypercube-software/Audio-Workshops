package com.hypercube.workshop.midiworkshop.api.ports.remote.client.transport;

/**
 * Client connection mode selected to reach a remote MPM server.
 */
public enum RemoteTransportMode {
    /**
     * Reliable WebSocket connection multiplexed per MPM server.
     */
    WEB,
    /**
     * Direct TCP+UDP sockets.
     */
    DIRECT
}
