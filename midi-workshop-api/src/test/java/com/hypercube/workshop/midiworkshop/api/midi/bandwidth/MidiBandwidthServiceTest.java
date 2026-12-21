package com.hypercube.workshop.midiworkshop.api.midi.bandwidth;

import com.hypercube.workshop.midiworkshop.api.CustomMidiEvent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import javax.sound.midi.InvalidMidiDataException;
import javax.sound.midi.ShortMessage;
import javax.sound.midi.SysexMessage;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class MidiBandwidthServiceTest {
    private static final long MILLIS = 1_000_000L;

    private MidiBandwidthService service;
    private List<CustomMidiEvent> sent;

    @BeforeEach
    void setUp() {
        service = new MidiBandwidthService(() -> 0L, 10, false);
        sent = new ArrayList<>();
    }

    @Test
    void sendsFirstMessageThenDropsAndReplaysTheLatestOne() throws Exception {
        MidiBandwidthGate gate = service.getOrCreateGate("output", 100, sent::add);
        CustomMidiEvent first = cc(1);
        CustomMidiEvent second = cc(2);
        CustomMidiEvent third = cc(3);

        gate.send(first);
        assertEquals(List.of(first), sent);

        // 3 bytes at 100 B/s costs 30 ms: both messages are dropped, only the latest is kept.
        gate.send(second);
        gate.send(third);
        assertEquals(List.of(first), sent);

        service.tick(29 * MILLIS);
        assertEquals(List.of(first), sent);

        service.tick(1 * MILLIS);
        assertEquals(List.of(first, third), sent);

        service.tick(100 * MILLIS);
        assertEquals(List.of(first, third), sent);
    }

    @Test
    void sendsBatchAtomicallyAndReplaysTheLatestBatchAsAWhole() throws Exception {
        MidiBandwidthGate gate = service.getOrCreateGate("output", 100, sent::add);
        CustomMidiEvent firstCoarse = sysex(4);
        CustomMidiEvent firstFine = sysex(4);
        CustomMidiEvent secondCoarse = sysex(4);
        CustomMidiEvent secondFine = sysex(4);

        gate.sendBatch(List.of(firstCoarse, firstFine));
        assertEquals(List.of(firstCoarse, firstFine), sent);

        // 8 bytes at 100 B/s costs 80 ms: the whole next batch is kept pending.
        gate.sendBatch(List.of(secondCoarse, secondFine));
        assertEquals(List.of(firstCoarse, firstFine), sent);

        service.tick(79 * MILLIS);
        assertEquals(List.of(firstCoarse, firstFine), sent);

        service.tick(1 * MILLIS);
        assertEquals(List.of(firstCoarse, firstFine, secondCoarse, secondFine), sent);
    }

    @Test
    void newerBatchDuringRecoveryReplacesThePendingBatch() throws Exception {
        MidiBandwidthGate gate = service.getOrCreateGate("output", 100, sent::add);
        CustomMidiEvent firstCoarse = sysex(4);
        CustomMidiEvent firstFine = sysex(4);
        CustomMidiEvent droppedCoarse = sysex(4);
        CustomMidiEvent droppedFine = sysex(4);
        CustomMidiEvent latestCoarse = sysex(4);
        CustomMidiEvent latestFine = sysex(4);

        gate.sendBatch(List.of(firstCoarse, firstFine));
        gate.sendBatch(List.of(droppedCoarse, droppedFine));
        service.tick(10 * MILLIS);
        gate.sendBatch(List.of(latestCoarse, latestFine));
        service.tick(69 * MILLIS);
        assertEquals(List.of(firstCoarse, firstFine), sent);

        service.tick(1 * MILLIS);
        assertEquals(List.of(firstCoarse, firstFine, latestCoarse, latestFine), sent);
    }

    @Test
    void newerMessageDuringRecoveryReplacesThePendingOne() throws Exception {
        MidiBandwidthGate gate = service.getOrCreateGate("output", 100, sent::add);
        CustomMidiEvent first = cc(1);
        CustomMidiEvent second = cc(2);
        CustomMidiEvent third = cc(3);

        gate.send(first);
        gate.send(second);
        service.tick(10 * MILLIS);
        gate.send(third);
        service.tick(19 * MILLIS);
        assertEquals(List.of(first), sent);

        service.tick(1 * MILLIS);
        assertEquals(List.of(first, third), sent);
    }

    @Test
    void nonThrottleableMessagesPassWithoutConsumingBudget() throws Exception {
        MidiBandwidthGate gate = service.getOrCreateGate("output", 100, sent::add);
        CustomMidiEvent first = cc(1);
        CustomMidiEvent note = noteOn();
        CustomMidiEvent second = cc(2);

        gate.send(first);
        gate.send(note);
        gate.send(second);
        assertEquals(List.of(first, note), sent);

        service.tick(30 * MILLIS);
        assertEquals(List.of(first, note, second), sent);
    }

    @Test
    void largeFrameIsAcceptedOnceAndChargedAsDebt() throws Exception {
        MidiBandwidthGate gate = service.getOrCreateGate("output", 100, sent::add);
        CustomMidiEvent large = sysex(250);
        CustomMidiEvent largeBis = sysex(250);

        gate.send(large);
        assertEquals(List.of(large), sent);
        gate.send(largeBis);
        assertEquals(List.of(large), sent);

        // 250 bytes at 100 B/s costs 2.5 s.
        service.tick(2_499 * MILLIS);
        assertEquals(List.of(large), sent);
        service.tick(1 * MILLIS);
        assertEquals(List.of(large, largeBis), sent);
    }

    @Test
    void reconfiguringTheSameKeyResetsBudgetAndPendingMessage() throws Exception {
        MidiBandwidthGate firstGate = service.getOrCreateGate("output", 100, sent::add);
        CustomMidiEvent first = cc(1);
        CustomMidiEvent dropped = cc(2);
        CustomMidiEvent afterReconfiguration = cc(3);

        firstGate.send(first);
        firstGate.send(dropped);
        MidiBandwidthGate reconfiguredGate = service.getOrCreateGate("output", 1000, sent::add);

        assertSame(firstGate, reconfiguredGate);
        assertEquals(1000, reconfiguredGate.getBytesPerSecond());
        assertEquals(1, service.getGateCount());

        reconfiguredGate.send(afterReconfiguration);
        assertEquals(List.of(first, afterReconfiguration), sent);

        // The dropped message was forgotten by the reconfiguration.
        service.tick(100 * MILLIS);
        assertEquals(List.of(first, afterReconfiguration), sent);
    }

    @Test
    void removingGateForgetsPendingMessage() throws Exception {
        MidiBandwidthGate gate = service.getOrCreateGate("output", 100, sent::add);
        CustomMidiEvent first = cc(1);
        CustomMidiEvent dropped = cc(2);
        gate.send(first);
        gate.send(dropped);

        service.removeGate("output");
        service.tick(1_000 * MILLIS);

        assertEquals(List.of(first), sent);
        assertEquals(0, service.getGateCount());
    }

    @Test
    void rejectsInvalidBandwidth() {
        assertThrows(IllegalArgumentException.class, () -> service.getOrCreateGate("zero", 0, sent::add));
        assertThrows(IllegalArgumentException.class, () -> service.getOrCreateGate("negative", -10, sent::add));
        assertEquals(0, service.getGateCount());
    }

    @Test
    void identifiesThrottleableMessages() throws Exception {
        assertTrue(MidiBandwidthService.isThrottleable(cc(1)));
        assertTrue(MidiBandwidthService.isThrottleable(sysex(4)));
        assertFalse(MidiBandwidthService.isThrottleable(noteOn()));
        assertFalse(MidiBandwidthService.isThrottleable(new CustomMidiEvent(new ShortMessage(ShortMessage.PROGRAM_CHANGE, 0, 1, 0))));
        assertFalse(MidiBandwidthService.isThrottleable(new CustomMidiEvent(new ShortMessage(ShortMessage.TIMING_CLOCK))));
        assertFalse(MidiBandwidthService.isThrottleable(null));
    }

    private static CustomMidiEvent cc(int value) throws InvalidMidiDataException {
        return new CustomMidiEvent(new ShortMessage(ShortMessage.CONTROL_CHANGE, 0, 7, value));
    }

    private static CustomMidiEvent noteOn() throws InvalidMidiDataException {
        return new CustomMidiEvent(new ShortMessage(ShortMessage.NOTE_ON, 0, 60, 100));
    }

    private static CustomMidiEvent sysex(int length) throws InvalidMidiDataException {
        byte[] data = new byte[length];
        data[0] = (byte) 0xF0;
        data[length - 1] = (byte) 0xF7;
        return new CustomMidiEvent(new SysexMessage(data, data.length));
    }
}
