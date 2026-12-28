package com.hypercube.workshop.midiworkshop.api.ports.remote.server;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NetworkEventSchedulerTest {

    @Test
    void dispatchesZeroDeltaEventsBackToBackInSequenceOrder() throws Exception {
        List<Long> dispatched = new CopyOnWriteArrayList<>();
        CountDownLatch done = new CountDownLatch(3);
        NetworkEventScheduler scheduler = new NetworkEventScheduler(packet -> {
            dispatched.add(packet.sequence());
            done.countDown();
        }, 100_000L);
        scheduler.start();
        try {
            long deadline = System.nanoTime() + 30_000_000L;
            // Scheduled out of sequence order: the scheduler orders by (deadline, sequence).
            scheduler.schedule(new NetworkPacket(null, deadline, 2L, 0L, new byte[]{2}));
            scheduler.schedule(new NetworkPacket(null, deadline, 0L, 0L, new byte[]{0}));
            scheduler.schedule(new NetworkPacket(null, deadline, 1L, 0L, new byte[]{1}));
            assertTrue(done.await(2, TimeUnit.SECONDS));
            assertEquals(List.of(0L, 1L, 2L), dispatched);
        } finally {
            scheduler.close();
        }
    }

    @Test
    void preservesRelativeDispatchTimingWhenPacketsAreOfferedOutOfOrder() throws Exception {
        List<Long> sequences = new CopyOnWriteArrayList<>();
        List<Long> dispatchTimes = new CopyOnWriteArrayList<>();
        CountDownLatch done = new CountDownLatch(4);
        NetworkEventScheduler scheduler = new NetworkEventScheduler(packet -> {
            sequences.add(packet.sequence());
            dispatchTimes.add(System.nanoTime());
            done.countDown();
        }, 100_000L);
        scheduler.start();
        try {
            long now = System.nanoTime();
            long firstDeadline = now + 100_000_000L; // 100 ms in the future
            long spacing = 80_000_000L; // 80 ms between source events
            // Offer the packets in a jittered, reordered fashion, always before their future
            // deadlines (no event is ever scheduled in the past).
            scheduler.schedule(new NetworkPacket(null, firstDeadline + 3 * spacing, 3L, 0L, new byte[]{3}));
            Thread.sleep(10);
            scheduler.schedule(new NetworkPacket(null, firstDeadline + spacing, 1L, 0L, new byte[]{1}));
            Thread.sleep(15);
            scheduler.schedule(new NetworkPacket(null, firstDeadline, 0L, 0L, new byte[]{0}));
            Thread.sleep(20);
            scheduler.schedule(new NetworkPacket(null, firstDeadline + 2 * spacing, 2L, 0L, new byte[]{2}));

            assertTrue(done.await(2, TimeUnit.SECONDS));
            assertEquals(List.of(0L, 1L, 2L, 3L), sequences, "source order must be preserved");
            for (int i = 1; i < dispatchTimes.size(); i++) {
                long intervalMs = (dispatchTimes.get(i) - dispatchTimes.get(i - 1)) / 1_000_000L;
                assertTrue(intervalMs >= 50 && intervalMs <= 130,
                        "interval " + i + " should stay near 80 ms, got " + intervalMs + " ms");
            }
        } finally {
            scheduler.close();
        }
    }

    @Test
    void aNewEarlierEventInterruptsTheWait() throws Exception {
        List<Long> dispatched = new CopyOnWriteArrayList<>();
        CountDownLatch done = new CountDownLatch(2);
        NetworkEventScheduler scheduler = new NetworkEventScheduler(packet -> {
            dispatched.add(packet.sequence());
            done.countDown();
        }, 100_000L);
        scheduler.start();
        try {
            long now = System.nanoTime();
            scheduler.schedule(new NetworkPacket(null, now + 500_000_000L, 1L, 0L, new byte[]{1}));
            Thread.sleep(20);
            scheduler.schedule(new NetworkPacket(null, now + 5_000_000L, 0L, 0L, new byte[]{0}));
            assertTrue(done.await(2, TimeUnit.SECONDS));
            assertTrue(dispatched.indexOf(0L) < dispatched.indexOf(1L),
                    "the earlier event should be dispatched first");
        } finally {
            scheduler.close();
        }
    }
}
