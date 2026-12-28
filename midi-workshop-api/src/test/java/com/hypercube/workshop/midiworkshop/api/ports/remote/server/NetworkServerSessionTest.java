package com.hypercube.workshop.midiworkshop.api.ports.remote.server;

import com.hypercube.workshop.midiworkshop.api.ports.remote.NetworkTiming;
import com.hypercube.workshop.midiworkshop.api.ports.remote.msg.NetWorkMessageOrigin;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NetworkServerSessionTest {
    public static final int NETWORK_ID = 1;
    private static final byte[] NOTE_ON = new byte[]{(byte) 0x90, 60, 100};
    private static final byte[] NOTE_OFF = new byte[]{(byte) 0x80, 60, 0};
    private static final long DELAY = 100_000_000L; // 100 ms
    private static final long MAX_LATENESS = 500_000_000L;
    NetworkServerSession session;

    @BeforeEach
    void init() {
        session = new NetworkServerSession(null, NETWORK_ID, null);
    }

    @Test
    void firstEventAnchorsTheTimelineWithThePlayoutDelay() {
        long now = 1_000_000_000L;
        NetworkPacket packet = session.acceptMidiPacket(NetWorkMessageOrigin.UDP, 1000L, 0L, NOTE_ON, now, DELAY, MAX_LATENESS)
                .orElseThrow();
        assertEquals(now + DELAY, packet.targetNanos());
        assertEquals(0L, packet.sequence());
    }

    @Test
    void deadlinesFollowTimestampDeltasNotArrivalTimes() {
        long now = 1_000_000_000L;
        // First event is emitted now; the second is emitted 25 ms later but experiences less
        // network delay, so it arrives only 30 ms after the first arrival (still after emission).
        session.acceptMidiPacket(NetWorkMessageOrigin.UDP, 1000L, 0L, NOTE_ON, now, DELAY, MAX_LATENESS);
        NetworkPacket second = session.acceptMidiPacket(NetWorkMessageOrigin.UDP, 1250L, 1L, NOTE_OFF, now + 30_000_000L,
                DELAY, MAX_LATENESS).orElseThrow();
        assertEquals(now + DELAY + 250L * NetworkTiming.TICK_NANOS, second.targetNanos());
    }

    @Test
    void duplicateSequenceIsIgnored() {
        long now = 1_000_000_000L;
        assertTrue(session.acceptMidiPacket(NetWorkMessageOrigin.UDP, 1000L, 7L, NOTE_ON, now, DELAY, MAX_LATENESS).isPresent());
        assertTrue(session.acceptMidiPacket(NetWorkMessageOrigin.TCP, 1000L, 7L, NOTE_ON, now + 1000, DELAY, MAX_LATENESS).isEmpty());
    }

    @Test
    void outOfOrderSequencesAreBothAcceptedWithoutWaiting() {
        long now = 1_000_000_000L;
        // Sequence 2 arrives before sequence 1: no head-of-line blocking, timestamps drive order.
        Optional<NetworkPacket> second = session.acceptMidiPacket(NetWorkMessageOrigin.UDP, 1050L, 2L, NOTE_ON, now, DELAY, MAX_LATENESS);
        Optional<NetworkPacket> first = session.acceptMidiPacket(NetWorkMessageOrigin.TCP, 1000L, 1L, NOTE_ON, now + 1_000_000L,
                DELAY, MAX_LATENESS);
        assertTrue(second.isPresent());
        assertTrue(first.isPresent());
        assertTrue(first.get().targetNanos() < second.get().targetNanos());
    }

    @Test
    void zeroDeltaEventsShareTheSameDeadlineAndKeepTheirSequence() {
        long now = 1_000_000_000L;
        NetworkPacket first = session.acceptMidiPacket(NetWorkMessageOrigin.UDP, 1000L, 10L, NOTE_ON, now, DELAY, MAX_LATENESS)
                .orElseThrow();
        NetworkPacket second = session.acceptMidiPacket(NetWorkMessageOrigin.UDP, 1000L, 11L, NOTE_ON, now, DELAY, MAX_LATENESS)
                .orElseThrow();
        assertEquals(first.targetNanos(), second.targetNanos());
        assertEquals(10L, first.sequence());
        assertEquals(11L, second.sequence());
    }

    @Test
    void overtakenNoteOnIsDroppedButNoteOffIsStillForwarded() {
        long now = 1_000_000_000L;
        NetworkPacket first = session.acceptMidiPacket(NetWorkMessageOrigin.UDP, 1000L, 5L, NOTE_ON, now, DELAY, MAX_LATENESS)
                .orElseThrow();
        session.markDispatched(first.targetNanos(), first.sequence());
        // Sequences 3 and 4 were emitted before sequence 5 (older timestamps) but their TCP copies
        // arrive late after sequence 5 has already been dispatched.
        assertTrue(session.acceptMidiPacket(NetWorkMessageOrigin.TCP, 900L, 4L, NOTE_ON, first.targetNanos() + 10_000_000L,
                DELAY, MAX_LATENESS).isEmpty());
        // A note-off is never dropped, to avoid a stuck note.
        NetworkPacket noteOff = session.acceptMidiPacket(NetWorkMessageOrigin.TCP, 900L, 3L, NOTE_OFF,
                first.targetNanos() + 10_000_000L, DELAY, MAX_LATENESS).orElseThrow();
        assertEquals(first.targetNanos() + 10_000_000L, noteOff.targetNanos());
    }

    @Test
    void tooLateEventsAreDropped() {
        long now = 1_000_000_000L;
        session.acceptMidiPacket(NetWorkMessageOrigin.UDP, 0L, 0L, NOTE_ON, now, 0L, MAX_LATENESS);
        // Target is anchored at now; an event far in the past is past max lateness.
        long lateNow = now + MAX_LATENESS + 1_000_000_000L;
        assertTrue(session.acceptMidiPacket(NetWorkMessageOrigin.TCP, 0L, 1L, NOTE_ON, lateNow, 0L, MAX_LATENESS).isEmpty());
        assertTrue(session.acceptMidiPacket(NetWorkMessageOrigin.TCP, 0L, 2L, NOTE_OFF, lateNow, 0L, MAX_LATENESS).isPresent());
    }

    @Test
    void clockStateKeepsTheLastTempoAcrossInactivity() {
        assertFalse(session.hasKnownClockTempo());
        assertTrue(session.acceptClockState(1L, true, 20_000_000L));
        assertTrue(session.isClockActive());
        assertTrue(session.acceptClockState(2L, true, 25_000_000L));
        assertEquals(25_000_000L, session.getLastClockTempoNanos());
        // Stale copy over the slower path must not overwrite the newer state.
        assertFalse(session.acceptClockState(1L, false, 0L));
        assertTrue(session.isClockActive());
        assertTrue(session.acceptClockState(3L, false, 0L));
        assertFalse(session.isClockActive());
        assertEquals(25_000_000L, session.getLastClockTempoNanos());
        session.activateLastClockTempo();
        assertTrue(session.isClockActive());
        assertEquals(25_000_000L, session.getLastClockTempoNanos());
    }

    @Test
    void outOfRangeClockPeriodIsRejected() {
        assertTrue(session.acceptClockState(1L, true, 35_700_000L));
        // 2 ms per tick would be 1250 BPM: rejected so a burst cannot accelerate the clock.
        assertFalse(session.acceptClockState(2L, true, 2_000_000L));
        assertEquals(35_700_000L, session.getLastClockTempoNanos());
    }

    @Test
    void sequenceWindowHandlesReorderingAndWrapAround() {
        SequenceWindow window = new SequenceWindow();
        assertTrue(window.accept(0xFFFFFFFEL));
        assertTrue(window.accept(0xFFFFFFFFL));
        assertTrue(window.accept(0L));
        assertTrue(window.accept(1L));
        assertFalse(window.accept(0L));
        assertFalse(window.accept(0xFFFFFFFFL));
        assertTrue(window.accept(0xFFFFFFFDL));
        assertFalse(window.accept(0xFFFFFFFDL));
    }
}
