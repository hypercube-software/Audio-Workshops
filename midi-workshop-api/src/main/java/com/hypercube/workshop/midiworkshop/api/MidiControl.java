package com.hypercube.workshop.midiworkshop.api;

public record MidiControl(int id, String name) {
    public static MidiControl fromId(int id) {
        return new MidiControl(id, MidiControlNames.nameOrFallback(id));
    }
}
