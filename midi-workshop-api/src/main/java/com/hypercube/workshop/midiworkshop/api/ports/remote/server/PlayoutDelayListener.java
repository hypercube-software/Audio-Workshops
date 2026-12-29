package com.hypercube.workshop.midiworkshop.api.ports.remote.server;

/**
 * Observe the automatic MIDI playout delay measured for each network session.
 */
public interface PlayoutDelayListener {
    /**
     * Called when the Ping/Pong probe has measured the automatic playout delay of a session.
     *
     * @param networkId session identifier (the network id of the bound device)
     * @param delayMs   measured playout delay in milliseconds
     */
    void onPlayoutDelayMeasured(long networkId, long delayMs);

    /**
     * Called when a session is closed, expired or replaced, so its measured delay is discarded.
     *
     * @param networkId session identifier
     */
    void onSessionClosed(long networkId);
}
