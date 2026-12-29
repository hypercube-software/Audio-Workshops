package com.hypercube.workshop.midiworkshop.api.ports.remote.client;

/**
 * Observe the MIDI playout delay advertised by a remote MPM server for each active session.
 */
public interface NetworkPlayoutDelayListener {
    /**
     * Called when the server sends the playout delay applied to the session.
     *
     * @param definition remote device definition, for instance {@code host:port:deviceName}
     * @param delayMs    playout delay in milliseconds
     */
    void onPlayoutDelay(String definition, long delayMs);

    /**
     * Called when the remote port is closed, so the delay of the session must be discarded.
     *
     * @param definition remote device definition
     */
    void onSessionClosed(String definition);
}
