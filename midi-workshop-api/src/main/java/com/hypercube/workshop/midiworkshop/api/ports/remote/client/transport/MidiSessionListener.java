package com.hypercube.workshop.midiworkshop.api.ports.remote.client.transport;

import com.hypercube.workshop.midiworkshop.api.CustomMidiEvent;
import com.hypercube.workshop.midiworkshop.api.ports.remote.msg.SessionErrorNetworkMessage;

/**
 * Events delivered by a remote MIDI session to its MIDI output port.
 */
public interface MidiSessionListener {
    void onMidiEvent(CustomMidiEvent event);

    /**
     * The server rejected or expired this session. The session must not reconnect.
     */
    void onSessionRejected(SessionErrorNetworkMessage error);

    /**
     * The server gracefully closed this session (end of remote access). The session must not
     * reconnect, and the port notifies the application.
     */
    void onServerClosed();

    /**
     * The server sent the MIDI playout delay applied to this session.
     */
    void onPlayoutDelay(long delayMs);
}
