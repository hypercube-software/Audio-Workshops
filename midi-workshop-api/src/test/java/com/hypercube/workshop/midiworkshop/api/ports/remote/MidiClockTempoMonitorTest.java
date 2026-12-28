package com.hypercube.workshop.midiworkshop.api.ports.remote;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MidiClockTempoMonitorTest {
    private final Object sourceA = new Object();
    private final Object sourceB = new Object();

    @BeforeEach
    @AfterEach
    void resetMonitor() {
        MidiClockTempoMonitor.reset();
    }

    @Test
    void publishesTheActiveSourceAndClearsWhenItStops() {
        List<Optional<MidiClockTempoMonitor.Tempo>> events = new CopyOnWriteArrayList<>();
        Consumer<Optional<MidiClockTempoMonitor.Tempo>> listener = events::add;
        MidiClockTempoMonitor.addListener(listener);
        try {
            assertTrue(MidiClockTempoMonitor.current().isEmpty());
            assertEquals(1, events.size(), "listener receives the initial empty state");

            // 70 BPM = 35.7 ms per tick.
            MidiClockTempoMonitor.update(sourceA, true, 35_700_000L);
            MidiClockTempoMonitor.Tempo tempo = MidiClockTempoMonitor.current().orElseThrow();
            assertEquals(70.0, tempo.bpm(), 0.1);
            assertEquals(35_700_000L, tempo.periodNanos());
            assertEquals(2, events.size());
            assertTrue(events.getLast().isPresent());

            // Refreshing the same tempo does not notify again.
            MidiClockTempoMonitor.update(sourceA, true, 35_700_000L);
            assertEquals(2, events.size());

            // Invalid period (>312 BPM) is ignored and removes the source.
            MidiClockTempoMonitor.update(sourceA, true, 2_000_000L);
            assertTrue(MidiClockTempoMonitor.current().isEmpty());
            assertEquals(3, events.size());
        } finally {
            MidiClockTempoMonitor.removeListener(listener);
        }
    }

    @Test
    void multipleSourcesKeepTheTempoActiveUntilTheLastOneStops() {
        MidiClockTempoMonitor.update(sourceA, true, 35_700_000L); // 70 BPM
        MidiClockTempoMonitor.update(sourceB, true, 17_850_000L); // 140 BPM
        assertEquals(70.0, MidiClockTempoMonitor.current().orElseThrow().bpm(), 0.1);

        MidiClockTempoMonitor.remove(sourceA);
        assertEquals(140.0, MidiClockTempoMonitor.current().orElseThrow().bpm(), 0.1);
        MidiClockTempoMonitor.remove(sourceB);
        assertTrue(MidiClockTempoMonitor.current().isEmpty());
    }
}
