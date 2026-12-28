package com.hypercube.workshop.midiworkshop.api.ports.remote.server;

import com.hypercube.workshop.midiworkshop.api.ports.remote.NetworkTiming;
import com.hypercube.workshop.midiworkshop.api.ports.remote.msg.NetWorkMessageOrigin;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Simulates imperfect network arrivals (jitter, reordering, UDP loss recovered by a TCP copy,
 * duplicates) and verifies that the server planner preserves the source sequence and its
 * relative timing exactly.
 */
class NetworkTimingPreservationTest {
    private static final long NETWORK_ID = 1L;
    private static final long NOW_BASE_NANOS = 1_000_000_000_000L;
    private static final long PLAYOUT_DELAY_NANOS = 200_000_000L;
    private static final long MAX_LATENESS_NANOS = 1_500_000_000L;

    private record SourceEvent(long timestampTicks, long sequence, byte[] payload) {
    }

    private record Arrival(long arrivalNanos, NetWorkMessageOrigin origin, SourceEvent event) {
    }

    @Test
    void clientSessionStartGapDoesNotChangePlannedTiming() {
        // Realistic gap between the client session start and the first played event:
        // 20 ms, 50 ms, 100 ms, 250 ms, 500 ms and 1 s.
        long[] clientStartGapsMs = {20L, 50L, 100L, 250L, 500L, 1_000L};
        long[] delayMs = {0, 150, 20, 170, 80, 10, 190, 40, 120, 60, 180, 5, 100, 140, 50, 90};

        for (long clientGapMs : clientStartGapsMs) {
            long clientGapTicks = clientGapMs * 10L; // 1 ms = 10 ticks of 100 us
            List<SourceEvent> source = sourceSequence(clientGapTicks);
            long baseSourceTicks = source.getFirst().timestampTicks();
            List<Arrival> arrivals = new ArrayList<>();
            for (int i = 0; i < source.size(); i++) {
                SourceEvent event = source.get(i);
                long sourceOffsetNanos = NetworkTiming.ticksToNanos(NetworkTiming.signedDelta(
                        event.timestampTicks(), baseSourceTicks));
                // Event emitted at client session start + gap + source offset, then arrives after
                // a positive network delay. The server session is already open at that point.
                long arrival = NOW_BASE_NANOS + clientGapMs * 1_000_000L + sourceOffsetNanos
                        + delayMs[i] * 1_000_000L;
                arrivals.add(new Arrival(arrival, NetWorkMessageOrigin.UDP, event));
            }
            arrivals.sort(Comparator.comparingLong(Arrival::arrivalNanos));
            List<NetworkPacket> planned = plan(source, arrivals);

            assertEquals(source.size(), planned.size());
            for (int i = 0; i < source.size(); i++) {
                NetworkPacket packet = planned.get(i);
                assertEquals(source.get(i).sequence(), packet.sequence());
                long expectedOffsetNanos = NetworkTiming.ticksToNanos(NetworkTiming.signedDelta(
                        source.get(i).timestampTicks(), baseSourceTicks));
                assertEquals(expectedOffsetNanos, packet.targetNanos() - planned.getFirst().targetNanos(),
                        "client session start gap " + clientGapMs + " ms");
            }
        }
    }

    @Test
    void preservesSourceOrderAndRelativeTimingThroughNetworkContention() {
        List<SourceEvent> source = sourceSequence();
        // All delays are below the 200 ms playout budget but large enough to reorder arrivals.
        long[] delayMs = {0, 150, 20, 170, 80, 10, 190, 40, 120, 60, 180, 5, 100, 140, 50, 90};
        // Sequence 5 loses its UDP copy: only the slower TCP copy arrives (still before its deadline).
        int lostUdpIndex = 5;
        // Some sequences are duplicated over the other transport; duplicates must be ignored.
        List<Integer> duplicates = List.of(2, 7, 10, 15);

        List<Arrival> arrivals = new ArrayList<>();
        long baseTimestampTicks = source.getFirst().timestampTicks();
        for (int i = 0; i < source.size(); i++) {
            SourceEvent event = source.get(i);
            long sourceOffsetNanos = NetworkTiming.ticksToNanos(NetworkTiming.signedDelta(
                    event.timestampTicks(), baseTimestampTicks));
            // Emission time is NOW_BASE + source offset; arrival is emission plus a non-negative
            // network delay, so no packet is ever received before it was emitted.
            long arrival = NOW_BASE_NANOS + sourceOffsetNanos + delayMs[i] * 1_000_000L;
            if (i == lostUdpIndex) {
                arrivals.add(new Arrival(arrival, NetWorkMessageOrigin.TCP, event));
            } else {
                arrivals.add(new Arrival(arrival, NetWorkMessageOrigin.UDP, event));
                if (duplicates.contains(i)) {
                    arrivals.add(new Arrival(arrival + 5_000_000L, NetWorkMessageOrigin.TCP, event));
                }
            }
        }
        // Deliver in real arrival order (contention reorders many packets).
        arrivals.sort(Comparator.comparingLong(Arrival::arrivalNanos)
                .thenComparing(arrival -> arrival.origin() == NetWorkMessageOrigin.UDP ? 0 : 1));

        List<NetworkPacket> contended = plan(source, arrivals);
        List<NetworkPacket> ideal = plan(source, idealArrivals(source));

        // Every source event is present exactly once, in source order.
        assertEquals(source.size(), contended.size(), "duplicates dropped and lost UDP recovered");
        List<Long> contendedSequences = contended.stream()
                .map(NetworkPacket::sequence)
                .toList();
        List<Long> sourceSequences = source.stream()
                .map(SourceEvent::sequence)
                .toList();
        assertEquals(sourceSequences, contendedSequences, "source order must be preserved");

        // The planned deadlines are identical to an ideal (no contention) delivery.
        for (int i = 0; i < source.size(); i++) {
            NetworkPacket expected = ideal.get(i);
            NetworkPacket actual = contended.get(i);
            assertEquals(expected.sequence(), actual.sequence());
            assertEquals(expected.targetNanos(), actual.targetNanos(),
                    "sequence " + actual.sequence() + " must keep its planned deadline");
        }

        // Relative intervals between consecutive events match the source timestamps exactly.
        long baseSourceTicks = source.getFirst().timestampTicks();
        for (int i = 0; i < source.size(); i++) {
            long expectedOffsetNanos = NetworkTiming.ticksToNanos(NetworkTiming.signedDelta(
                    source.get(i).timestampTicks(), baseSourceTicks));
            long actualOffsetNanos = contended.get(i).targetNanos() - contended.getFirst().targetNanos();
            assertEquals(expectedOffsetNanos, actualOffsetNanos,
                    "interval of sequence " + source.get(i).sequence() + " must match the source");
        }

        // Zero-delta chord events share the same deadline and stay ordered by sequence.
        assertEquals(contended.get(4).targetNanos(), contended.get(5).targetNanos());
        assertEquals(4L, contended.get(4).sequence());
        assertEquals(5L, contended.get(5).sequence());
    }

    @Test
    void aLostEventThatArrivesTooLateDoesNotBlockFollowingEvents() {
        List<SourceEvent> source = sourceSequence();
        int lostIndex = 3;
        List<Arrival> arrivals = new ArrayList<>();
        long baseTimestampTicks = source.getFirst().timestampTicks();
        for (int i = 0; i < source.size(); i++) {
            SourceEvent event = source.get(i);
            long sourceOffsetNanos = NetworkTiming.ticksToNanos(NetworkTiming.signedDelta(
                    event.timestampTicks(), baseTimestampTicks));
            // Emission time is NOW_BASE + source offset. The lost event only arrives through TCP
            // far after its deadline; all others are on time. Delays are always positive.
            long delayMs = i == lostIndex ? 2_000 : 10 + (i % 4) * 15;
            arrivals.add(new Arrival(NOW_BASE_NANOS + sourceOffsetNanos + delayMs * 1_000_000L,
                    i == lostIndex ? NetWorkMessageOrigin.TCP : NetWorkMessageOrigin.UDP, event));
        }
        arrivals.sort(Comparator.comparingLong(Arrival::arrivalNanos));

        List<NetworkPacket> planned = plan(source, arrivals);

        // The stale event is discarded (it could not be played in time) but it blocks nothing:
        // every following event keeps its original source deadline.
        assertEquals(source.size() - 1, planned.size());
        assertTrue(planned.stream()
                .noneMatch(packet -> packet.sequence() == source.get(lostIndex).sequence()));
        long baseSourceTicks = source.getFirst().timestampTicks();
        for (NetworkPacket packet : planned) {
            SourceEvent origin = source.stream()
                    .filter(event -> event.sequence() == packet.sequence())
                    .findFirst()
                    .orElseThrow();
            long expectedOffsetNanos = NetworkTiming.ticksToNanos(NetworkTiming.signedDelta(
                    origin.timestampTicks(), baseSourceTicks));
            assertEquals(expectedOffsetNanos, packet.targetNanos() - planned.getFirst().targetNanos(),
                    "sequence " + packet.sequence() + " must not be shifted by the lost event");
        }
    }

    private static List<NetworkPacket> plan(List<SourceEvent> source, List<Arrival> arrivals) {
        NetworkServerSession session = new NetworkServerSession(null, NETWORK_ID, null);
        List<NetworkPacket> accepted = new ArrayList<>();
        arrivals.stream()
                .sorted(Comparator.comparingLong(Arrival::arrivalNanos))
                .forEach(arrival -> session.acceptMidiPacket(arrival.origin(), arrival.event().timestampTicks(),
                                arrival.event().sequence(), arrival.event().payload(), arrival.arrivalNanos(),
                                PLAYOUT_DELAY_NANOS, MAX_LATENESS_NANOS)
                        .ifPresent(accepted::add));
        // This is the order in which the server scheduler would dispatch them.
        accepted.sort(Comparator.comparingLong(NetworkPacket::targetNanos)
                .thenComparingLong(NetworkPacket::sequence));
        return accepted;
    }

    private static List<Arrival> idealArrivals(List<SourceEvent> source) {
        long baseTimestampTicks = source.getFirst().timestampTicks();
        List<Arrival> arrivals = new ArrayList<>();
        for (SourceEvent event : source) {
            long sourceOffsetNanos = NetworkTiming.ticksToNanos(NetworkTiming.signedDelta(
                    event.timestampTicks(), baseTimestampTicks));
            arrivals.add(new Arrival(NOW_BASE_NANOS + sourceOffsetNanos, NetWorkMessageOrigin.UDP, event));
        }
        return arrivals;
    }

    /**
     * 16 events spaced by 80 ms (ideal 16th notes at 187.5 BPM), with a zero-delta two-note chord
     * at positions 4/5.
     */
    private static List<SourceEvent> sourceSequence() {
        return sourceSequence(12_345L);
    }

    private static List<SourceEvent> sourceSequence(long baseTicks) {
        long[] offsetsTicks = {
                0, 800, 1600, 2400,
                3200, 3200,
                4000, 4800, 5600, 6400, 7200, 8000, 8800, 9600, 10400, 11200
        };
        List<SourceEvent> source = new ArrayList<>();
        for (int i = 0; i < offsetsTicks.length; i++) {
            byte[] payload = new byte[]{(byte) 0x90, (byte) (60 + i), (byte) (100 - (i % 8))};
            source.add(new SourceEvent(baseTicks + offsetsTicks[i], i, payload));
        }
        return source;
    }
}
