package com.hypercube.workshop.midiworkshop.api.ports.remote.server;

import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ServerMidiClockTest {

    @Test
    void generatesTicksOnlyWhenActivatedAndKeepsLastTempo() throws Exception {
        AtomicInteger ticks = new AtomicInteger();
        ServerMidiClock clock = new ServerMidiClock("test", ticks::incrementAndGet);
        try {
            Thread.sleep(60);
            assertEquals(0, ticks.get(), "no clock must be generated before activation");

            clock.applyState(true, 10_000_000L); // 10 ms per tick
            Thread.sleep(150);
            int activeTicks = ticks.get();
            assertTrue(activeTicks >= 4 && activeTicks <= 20, "expected roughly 10 fps clock, got " + activeTicks + " ticks");

            clock.applyState(false, 0L);
            Thread.sleep(50);
            int stoppedTicks = ticks.get();
            Thread.sleep(80);
            assertEquals(stoppedTicks, ticks.get(), "stopped clock must not emit ticks");

            // Reactivation with the previous period resumes without any new tempo value.
            clock.applyState(true, 0L);
            Thread.sleep(100);
            assertTrue(ticks.get() > stoppedTicks, "reactivated clock should resume ticking");
        } finally {
            clock.close();
        }
    }
}
