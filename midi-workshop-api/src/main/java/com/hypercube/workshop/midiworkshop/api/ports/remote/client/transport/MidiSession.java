package com.hypercube.workshop.midiworkshop.api.ports.remote.client.transport;

import com.hypercube.workshop.midiworkshop.api.CustomMidiEvent;

/**
 * Logical remote MIDI session for one synthesizer. A direct transport backs it with a dedicated
 * TCP+UDP socket pair; a WebSocket transport backs several sessions with one shared WebSocket.
 */
public interface MidiSession extends AutoCloseable {
    long getNetworkId();

    /**
     * @return true when the session is currently able to send and receive messages
     */
    boolean isConnected();

    /**
     * Send one MIDI event. While the transport is reconnecting the event is dropped, like the
     * historical direct implementation.
     */
    void sendMidi(CustomMidiEvent event);

    @Override
    void close();
}
