package com.hypercube.workshop.midiworkshop.api.ports.remote.client;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MidiClockTempoTrackerTest {

    private record State(boolean active, long periodNanos) {
    }

    @Test
    void reportsTempoOnlyAfterObservingClockTicksAndKeepsItAcrossTimeout() throws Exception {
        List<State> states = new CopyOnWriteArrayList<>();
        try (MidiClockTempoTracker tracker = new MidiClockTempoTracker((active, period) -> states.add(new State(active, period)))) {
            assertFalse(tracker.isClockObserved());
            tracker.onTransportStart();
            assertTrue(states.isEmpty(), "no clock message without a single F8");

            for (int i = 0; i < 8; i++) {
                Thread.sleep(10);
                tracker.onClockTick();
            }
            assertTrue(tracker.isClockObserved());
            assertFalse(states.isEmpty());
            State last = states.get(states.size() - 1);
            assertTrue(last.active());
            assertTrue(last.periodNanos() > 5_000_000L && last.periodNanos() < 100_000_000L,
                    "unexpected measured period " + last.periodNanos());
            long learned = tracker.getLastPeriodNanos();

            // Clock stops: the watchdog reports inactive but the tempo is kept.
            Thread.sleep(400);
            assertFalse(tracker.isActive());
            State stopped = states.get(states.size() - 1);
            assertFalse(stopped.active());
            assertEquals(learned, tracker.getLastPeriodNanos());

            // A later transport Start restarts the clock at the last known tempo.
            int before = states.size();
            tracker.onTransportStart();
            assertEquals(before + 1, states.size());
            assertTrue(states.get(states.size() - 1).active());
            assertEquals(learned, states.get(states.size() - 1).periodNanos());
        }
    }

    @Test
    void burstsAndEchoedClockTicksDoNotAccelerateTheTempo() {
        AtomicLong now = new AtomicLong(1_000_000_000L);
        List<State> states = new CopyOnWriteArrayList<>();
        try (MidiClockTempoTracker tracker = new MidiClockTempoTracker(
                (active, period) -> states.add(new State(active, period)), now::get, false)) {
            long period70 = 35_700_000L; // 70 BPM
            // First tick only arms the measurement; all following ticks are regular 70 BPM ticks.
            tracker.onClockTick();
            for (int i = 0; i < 10; i++) {
                advance(now, period70);
                tracker.onClockTick();
            }
            assertEquals(period70, tracker.getLastPeriodNanos());
            int stateCount = states.size();
            long reported = states.get(states.size() - 1).periodNanos();
            assertTrue(reported >= period70 - 500_000L && reported <= period70 + 500_000L);

            // A short burst (three fast ticks followed by a normal tick) must not change the tempo.
            for (int i = 0; i < 3; i++) {
                advance(now, 10_000_000L);
                tracker.onClockTick();
            }
            advance(now, period70);
            tracker.onClockTick();
            assertEquals(period70, tracker.getLastPeriodNanos());
            assertEquals(stateCount, states.size(), "a transient burst must not emit a tempo change");

            // Alternating echoed ticks (10 ms / 25 ms instead of 35.7 ms) must not drift the tempo.
            for (int i = 0; i < 10; i++) {
                advance(now, (i % 2 == 0) ? 10_000_000L : 25_000_000L);
                tracker.onClockTick();
            }
            assertEquals(period70, tracker.getLastPeriodNanos());
            assertEquals(stateCount, states.size(), "echoed ticks must not emit a tempo change");

            // A real and sustained tempo change (70 -> 140 BPM) is accepted after confirmation.
            long period140 = 17_850_000L;
            for (int i = 0; i < 6; i++) {
                advance(now, period140);
                tracker.onClockTick();
            }
            assertEquals(period140, tracker.getLastPeriodNanos());
            assertEquals(period140, states.get(states.size() - 1).periodNanos());

            // Bursts below 8 ms (more than ~312 BPM) are ignored entirely.
            for (int i = 0; i < 5; i++) {
                advance(now, 2_000_000L);
                tracker.onClockTick();
            }
            assertEquals(period140, tracker.getLastPeriodNanos());
        }
    }

    @Test
    void smallClockJitterDoesNotEmitTempoChanges() {
        AtomicLong now = new AtomicLong(1_000_000_000L);
        List<State> states = new CopyOnWriteArrayList<>();
        try (MidiClockTempoTracker tracker = new MidiClockTempoTracker(
                (active, period) -> states.add(new State(active, period)), now::get, false)) {
            tracker.onClockTick();
            for (int i = 0; i < 12; i++) {
                advance(now, 35_700_000L);
                tracker.onClockTick();
            }
            int stateCount = states.size();
            long reported = tracker.getLastPeriodNanos();

            // +/-2 % tick jitter around 70 BPM must be averaged out, not reported as tempo changes.
            for (int i = 0; i < 96; i++) {
                advance(now, (i % 2 == 0) ? 35_000_000L : 36_400_000L);
                tracker.onClockTick();
            }
            assertEquals(stateCount, states.size(), "small jitter must not emit tempo updates");
            assertTrue(Math.abs(tracker.getLastPeriodNanos() - reported) < 200_000L);
        }
    }

    private static void advance(AtomicLong now, long nanos) {
        now.addAndGet(nanos);
    }
}
