package com.hypercube.workshop.midiworkshop.api.ports.remote.server;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PlayoutDelayProbeTest {

    @Test
    void noSampleFallsBackToTheDefaultDelay() {
        assertEquals(NetworkServer.DEFAULT_FALLBACK_PLAYOUT_DELAY_MS, PlayoutDelayProbe.computeDelayMs(List.of()));
        assertEquals(NetworkServer.DEFAULT_FALLBACK_PLAYOUT_DELAY_MS, PlayoutDelayProbe.computeDelayMs(null));
    }

    @Test
    void stableNetworkGivesTheMinimumDelay() {
        // RTT between 20 ms and 22 ms: jitter 2 ms + 20 ms margin => 22 ms.
        List<Long> rtts = List.of(20_000_000L, 21_000_000L, 22_000_000L, 20_500_000L);
        assertEquals(22L, PlayoutDelayProbe.computeDelayMs(rtts));
    }

    @Test
    void jitterIncreasesTheDelayUpToTheMaximum() {
        // RTT spread of 80 ms + 20 ms margin => 100 ms.
        List<Long> rtts = List.of(30_000_000L, 110_000_000L, 40_000_000L, 70_000_000L);
        assertEquals(100L, PlayoutDelayProbe.computeDelayMs(rtts));

        // Extreme spread is capped at 300 ms.
        assertEquals(300L, PlayoutDelayProbe.computeDelayMs(List.of(1_000_000L, 1_000_000_000L)));
        assertEquals(20L, PlayoutDelayProbe.computeDelayMs(List.of(5_000_000L, 5_000_000L)));
    }
}
