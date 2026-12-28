package com.hypercube.workshop.midiworkshop.api.ports.remote.client;

import com.hypercube.workshop.midiworkshop.api.ports.remote.NetworkTiming;
import lombok.RequiredArgsConstructor;

import java.util.concurrent.atomic.AtomicLong;

/**
 * Per-connection client state: the timestamp anchor and the event/clock sequence counters.
 * A new instance is created for every physical connection so timestamps and sequences restart
 * from zero after a reconnection, matching the new server session.
 */
@RequiredArgsConstructor
public class NetworkClientSession {
    private final long startNanos = System.nanoTime();
    private final AtomicLong sequenceCounter = new AtomicLong();
    private final AtomicLong clockSequenceCounter = new AtomicLong();

    /**
     * @return cumulative elapsed time since the start of this connection, in 100 microsecond ticks
     */
    public long timestampTicks() {
        return NetworkTiming.nanosToTicks(System.nanoTime() - startNanos);
    }

    public long getNextSequence() {
        return NetworkTiming.unsigned32(sequenceCounter.getAndIncrement());
    }

    public long getNextClockSequence() {
        return NetworkTiming.unsigned32(clockSequenceCounter.getAndIncrement());
    }
}
