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

    /**
     * Send the clock state observed by the client. Raw MIDI clock ticks (F8) are not forwarded:
     * the server regenerates them locally from the period carried by this message.
     *
     * @param active          true when the source clock is running
     * @param tickPeriodNanos period between two F8 ticks in nanoseconds, or 0 when unknown
     */
    void sendClockTempo(boolean active, long tickPeriodNanos);

    /**
     * Reply to a server timing probe used to choose the automatic playout delay.
     */
    void sendPong(long pingId);

    @Override
    void close();
}
