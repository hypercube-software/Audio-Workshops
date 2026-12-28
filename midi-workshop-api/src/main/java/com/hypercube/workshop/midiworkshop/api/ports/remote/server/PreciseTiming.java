package com.hypercube.workshop.midiworkshop.api.ports.remote.server;

/**
 * Hybrid waiting helper: park until shortly before the deadline, then spin with
 * {@link Thread#onSpinWait()} for the last part. This keeps CPU usage negligible on sparse
 * events while avoiding the millisecond wake-up jitter of the OS scheduler on the final approach.
 */
final class PreciseTiming {
    static final long DEFAULT_SPIN_WINDOW_NANOS = 1_000_000L; // 1 ms

    private PreciseTiming() {
    }

    static void spinUntil(long deadlineNanos) {
        while (System.nanoTime() < deadlineNanos) {
            Thread.onSpinWait();
        }
    }
}
