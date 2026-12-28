package com.hypercube.workshop.midiworkshop.api.ports.remote.server;

import com.hypercube.workshop.midiworkshop.api.ports.remote.NetworkTiming;

import java.util.Arrays;

/**
 * Bounded deduplication window for the 32-bit event sequence numbers.
 * <p>The bit at distance {@code d} from {@code highest} records whether sequence
 * {@code highest - d} has already been accepted. Sequence numbers arriving far behind the window
 * are considered stale duplicates. The window is large enough to absorb late TCP copies while
 * UDP keeps carrying new events.</p>
 */
public final class SequenceWindow {
    public static final int WINDOW_BITS = 8192;
    private static final int WORDS = WINDOW_BITS / Long.SIZE;

    private final long[] words = new long[WORDS];
    private boolean initialized;
    private long highest;

    /**
     * @return true the first time this sequence is presented, false for a duplicate or an event
     *         too old to be distinguished from a duplicate
     */
    public synchronized boolean accept(long sequence) {
        long seq = NetworkTiming.unsigned32(sequence);
        if (!initialized) {
            initialized = true;
            highest = seq;
            Arrays.fill(words, 0L);
            words[0] = 1L;
            return true;
        }
        long delta = NetworkTiming.signedDelta(seq, highest);
        if (delta > 0) {
            shift((int) delta);
            highest = seq;
            words[0] |= 1L;
            return true;
        }
        long distance = -delta;
        if (distance >= WINDOW_BITS) {
            return false;
        }
        int index = (int) distance;
        long mask = 1L << (index & 63);
        int word = index >>> 6;
        if ((words[word] & mask) != 0) {
            return false;
        }
        words[word] |= mask;
        return true;
    }

    private void shift(int amount) {
        if (amount >= WINDOW_BITS) {
            Arrays.fill(words, 0L);
            return;
        }
        int wordShift = amount / Long.SIZE;
        int bitShift = amount % Long.SIZE;
        for (int i = WORDS - 1; i >= 0; i--) {
            int src = i - wordShift;
            long value = 0L;
            if (src >= 0) {
                value = words[src] << bitShift;
                if (bitShift != 0 && src - 1 >= 0) {
                    value |= words[src - 1] >>> (Long.SIZE - bitShift);
                }
            }
            words[i] = value;
        }
    }
}
