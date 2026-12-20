package com.hypercube.workshop.midiworkshop.api;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MidiControlNamesTest {
    @Test
    void resolvesStandardControlChangeNames() {
        assertEquals("Modulation Wheel", MidiControlNames.nameOrFallback(1));
        assertEquals("Channel Volume (MSB)", MidiControlNames.nameOrFallback(7));
        assertEquals("Resonance", MidiControlNames.nameOrFallback(71));
        assertEquals("Frequency Cutoff", MidiControlNames.nameOrFallback(74));
        assertEquals("All Notes Off", MidiControlNames.nameOrFallback(123));
        assertEquals("Modulation Wheel", MidiControl.fromId(1)
                .name());
    }

    @Test
    void fallsBackToTheHexNumberForUnknownControllers() {
        assertTrue(MidiControlNames.findName(21)
                .isEmpty());
        assertEquals("CC 0x15", MidiControlNames.nameOrFallback(21));
        assertEquals("CC 0x15", MidiControl.fromId(21)
                .name());
    }
}
