package com.hypercube.workshop.midiworkshop.api;

import com.hypercube.workshop.midiworkshop.api.ports.local.out.MidiOutPort;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MidiPortsManagerRemoteTest {
    private static final String DEFINITION = "127.0.0.1:10192:Mock";

    @Test
    void closingARemotePortForgetsItSoTheNextOpeningUsesTheNewCredentials() {
        // GIVEN: a cached remote output, created without any connection
        MidiPortsManager midiPortsManager = new MidiPortsManager();
        MidiOutPort first = midiPortsManager.getOutput(DEFINITION)
                .orElseThrow();

        // WHEN
        midiPortsManager.closeOutput(DEFINITION);

        // THEN: the next lookup creates a fresh port, which reads the current password
        assertTrue(midiPortsManager.getOutputs()
                .isEmpty());
        MidiOutPort second = midiPortsManager.getOutput(DEFINITION)
                .orElseThrow();
        assertNotSame(first, second);
    }
}
