package com.hypercube.workshop.midiworkshop.api.ports.remote.client.transport;

/**
 * Client-side transport endpoint (one MPM server). Implementations create logical sessions per
 * synthesizer and hide whether they use raw TCP+UDP sockets or a multiplexed WebSocket.
 */
public interface MidiTransport extends AutoCloseable {
    /**
     * Open a session and send OPEN_SESSION. Synchronous: returns once the physical connection is
     * established and the open message has been sent.
     */
    MidiSession openSession(SessionParameters parameters, MidiSessionListener listener);

    /**
     * @return true when no session remains on this transport
     */
    boolean isEmpty();

    @Override
    void close();
}
