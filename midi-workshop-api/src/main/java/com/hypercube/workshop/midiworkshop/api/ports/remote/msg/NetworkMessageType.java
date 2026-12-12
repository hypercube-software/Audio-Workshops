package com.hypercube.workshop.midiworkshop.api.ports.remote.msg;

public enum NetworkMessageType {
    OPEN_SESSION,
    CLOSE_SESSION,
    MIDI_EVENT,
    AUTHENTICATION_FAILED,
    SESSION_EXPIRED
}
