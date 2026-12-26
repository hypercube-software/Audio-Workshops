package com.hypercube.workshop.midiworkshop.api.ports.remote.msg;

/**
 * How a client must connect SonoBus for the active remote session, as announced by the MPM
 * server in {@code SESSION_CONFIG}.
 */
public enum SonoBusMode {
    /**
     * SonoBus is not used for this session.
     */
    DISABLED,
    /**
     * SonoBus connects directly to the endpoint advertised in {@code SESSION_CONFIG}.
     */
    DIRECT,
    /**
     * SonoBus traffic is tunnelled over the MPM WebSocket; the client connects SonoBus to its
     * local tunnel endpoint.
     */
    TUNNEL
}
