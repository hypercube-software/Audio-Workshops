package com.hypercube.workshop.midiworkshop.api.ports.remote.msg;

import lombok.Getter;

/**
 * Types of network messages exchanged between MPM clients and servers.
 * <p>The ordinal is the wire value: existing values must never be renumbered. The session
 * discovery messages ({@link #QUERY_SESSION} and {@link #SESSION_CONFIG}) are the only ones
 * without a {@code networkId}.</p>
 */
@Getter
public enum NetworkMessageType {
    OPEN_SESSION(true),
    CLOSE_SESSION(true),
    MIDI_EVENT(true),
    AUTHENTICATION_FAILED(true),
    SESSION_EXPIRED(true),
    QUERY_SESSION(false),
    SESSION_CONFIG(false),
    CLOCK_TEMPO(true),
    PING(true),
    PONG(true),
    PLAYOUT_DELAY(true);

    private final boolean networkId;

    NetworkMessageType(boolean networkId) {
        this.networkId = networkId;
    }
}
