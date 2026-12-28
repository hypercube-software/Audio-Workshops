package com.hypercube.workshop.midiworkshop.api.ports.remote;

import lombok.experimental.UtilityClass;

/**
 * Shared timing constants and helpers of the remote MIDI protocol.
 * <p>Event timestamps are cumulative elapsed times since the start of the client session,
 * encoded on 32 bits in 100 microsecond ticks. That gives a range of about 4.97 days and a
 * resolution of 0.1 ms, which is well beyond the precision of MIDI serialization.</p>
 */
@UtilityClass
public class NetworkTiming {
    /**
     * Duration of one timestamp tick in nanoseconds.
     */
    public static final long TICK_NANOS = 100_000L;
    /**
     * Valid range for a MIDI clock tick period (24 ticks per quarter note): 8 ms is about
     * 312 BPM, 2 seconds is about 1.25 BPM. Anything outside is rejected as a burst or glitch.
     */
    public static final long MIN_CLOCK_TICK_PERIOD_NANOS = 8_000_000L;
    public static final long MAX_CLOCK_TICK_PERIOD_NANOS = 2_000_000_000L;
    private static final long UNSIGNED_32_MASK = 0xFFFFFFFFL;
    private static final long SIGN_32 = 0x80000000L;
    private static final long MOD_32 = 0x100000000L;

    /**
     * @return the elapsed time expressed in 100 microsecond ticks, truncated to 32 bits
     */
    public long nanosToTicks(long nanos) {
        return (nanos / TICK_NANOS) & UNSIGNED_32_MASK;
    }

    public long ticksToNanos(long ticks) {
        return (ticks & UNSIGNED_32_MASK) * TICK_NANOS;
    }

    public long unsigned32(long value) {
        return value & UNSIGNED_32_MASK;
    }

    /**
     * Compute the signed elapsed ticks between a reference timestamp and a newer timestamp,
     * wrapping modulo 2^32. This allows a session to cross the 32-bit wrap boundary while
     * keeping all event deadlines continuous.
     */
    public long signedDelta(long value, long reference) {
        long delta = ((value & UNSIGNED_32_MASK) - (reference & UNSIGNED_32_MASK)) & UNSIGNED_32_MASK;
        if (delta >= SIGN_32) {
            delta -= MOD_32;
        }
        return delta;
    }
}
