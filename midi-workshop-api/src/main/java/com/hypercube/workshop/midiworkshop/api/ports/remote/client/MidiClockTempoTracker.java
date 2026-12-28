package com.hypercube.workshop.midiworkshop.api.ports.remote.client;

import com.hypercube.workshop.midiworkshop.api.ports.remote.MidiClockTempoMonitor;
import com.hypercube.workshop.midiworkshop.api.ports.remote.NetworkTiming;
import lombok.extern.slf4j.Slf4j;

import java.util.Arrays;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.LongSupplier;

/**
 * Measures the tempo of an incoming MIDI clock (F8 stream) and reports tempo/state changes to a
 * remote session. Raw F8 ticks stay local: only tempo changes, start/stop and periodic refreshes
 * are sent over the network.
 * <p>The last known tempo survives clock inactivity so a later transport Start/Continue can
 * restart the server clock even after a long silence. If no F8 was ever observed, no tempo is
 * reported and the server never generates a clock.</p>
 * <p>Interval filtering rejects bursts, duplicates and echoed clock ticks: only small variations
 * around the current tempo update the median window, while a large tempo jump must be confirmed
 * by several consecutive consistent intervals before being accepted.</p>
 */
@Slf4j
public final class MidiClockTempoTracker implements AutoCloseable {
    @FunctionalInterface
    public interface Sink {
        void sendClockTempo(boolean active, long tickPeriodNanos);
    }

    private static final int WINDOW_SIZE = 24;
    private static final int JUMP_CONFIRM_COUNT = 4;
    private static final long NORMAL_LOW_PERCENT = 85L;
    private static final long NORMAL_HIGH_PERCENT = 115L;
    private static final long JUMP_CONSISTENCY_PERCENT = 20L;
    private static final long TEMPO_CHANGE_THRESHOLD_DIVISOR = 125L; // 0.8 %
    private static final long TEMPO_CHANGE_STABILITY_NANOS = 350_000_000L;
    private static final long MIN_UPDATE_INTERVAL_NANOS = 100_000_000L;
    private static final long REFRESH_INTERVAL_NANOS = 1_000_000_000L;
    private static final long WATCHDOG_INTERVAL_MS = 50L;
    private static final long MIN_TIMEOUT_NANOS = 200_000_000L;

    private final Sink sink;
    private final LongSupplier nanoClock;
    private final ScheduledExecutorService executor;
    private final ScheduledFuture<?> watchdog;
    private final long[] intervals = new long[WINDOW_SIZE];
    private final long[] jumpIntervals = new long[JUMP_CONFIRM_COUNT];

    private int intervalCount;
    private int nextInterval;
    private int jumpCount;
    private boolean hasLastTick;
    private long lastTickNanos;
    private long lastPeriodNanos;
    private long reportedPeriodNanos;
    private long lastSentNanos;
    private long pendingPeriodNanos;
    private long pendingSinceNanos;
    private boolean active;

    public MidiClockTempoTracker(Sink sink) {
        this(sink, System::nanoTime, true);
    }

    MidiClockTempoTracker(Sink sink, LongSupplier nanoClock, boolean enableWatchdog) {
        this.sink = sink;
        this.nanoClock = nanoClock;
        if (enableWatchdog) {
            this.executor = Executors.newSingleThreadScheduledExecutor(runnable -> {
                Thread thread = new Thread(runnable, "MidiClockTempoTracker");
                thread.setDaemon(true);
                return thread;
            });
            this.watchdog = executor.scheduleAtFixedRate(this::checkTimeout, WATCHDOG_INTERVAL_MS, WATCHDOG_INTERVAL_MS,
                    TimeUnit.MILLISECONDS);
        } else {
            this.executor = null;
            this.watchdog = null;
        }
    }

    public synchronized void onClockTick() {
        long now = nanoClock.getAsLong();
        if (!hasLastTick) {
            hasLastTick = true;
            lastTickNanos = now;
            return;
        }
        long interval = now - lastTickNanos;
        lastTickNanos = now;
        if (interval < NetworkTiming.MIN_CLOCK_TICK_PERIOD_NANOS
                || interval > NetworkTiming.MAX_CLOCK_TICK_PERIOD_NANOS) {
            resetWindow();
            resetJump();
            return;
        }
        if (lastPeriodNanos > 0 && interval > lastPeriodNanos * 4) {
            // Clock pause/restart, not a tempo.
            resetWindow();
            resetJump();
            return;
        }
        if (!active || lastPeriodNanos <= 0) {
            // Starting or restarting the clock: accept the measured period immediately.
            resetJump();
            addInterval(interval);
            long period = averagePeriod();
            if (period <= 0) {
                return;
            }
            lastPeriodNanos = period;
            pendingPeriodNanos = 0;
            sendState(true, period, now);
            return;
        }
        if (isNearCurrentTempo(interval, lastPeriodNanos)) {
            resetJump();
            addInterval(interval);
            long period = averagePeriod();
            if (period <= 0) {
                return;
            }
            lastPeriodNanos = period;
            if (changedEnough(period, reportedPeriodNanos)) {
                if (pendingPeriodNanos == 0 || !isWithinPercent(period, pendingPeriodNanos, JUMP_CONSISTENCY_PERCENT)) {
                    pendingPeriodNanos = period;
                    pendingSinceNanos = now;
                } else {
                    pendingPeriodNanos = period;
                }
                if (now - pendingSinceNanos >= TEMPO_CHANGE_STABILITY_NANOS
                        && now - lastSentNanos >= MIN_UPDATE_INTERVAL_NANOS) {
                    pendingPeriodNanos = 0;
                    sendState(true, period, now);
                }
            } else {
                pendingPeriodNanos = 0;
            }
        } else {
            pendingPeriodNanos = 0;
            handleTempoJumpCandidate(interval, now);
        }
    }

    /**
     * Called when a transport Start/Continue is observed. If the clock is currently inactive but a
     * last tempo is known, the server is asked to restart its local clock at that tempo.
     */
    public synchronized void onTransportStart() {
        if (!active && lastPeriodNanos > 0) {
            sendState(true, lastPeriodNanos, nanoClock.getAsLong());
        }
    }

    public synchronized boolean isClockObserved() {
        return lastPeriodNanos > 0;
    }

    public synchronized long getLastPeriodNanos() {
        return lastPeriodNanos;
    }

    public synchronized boolean isActive() {
        return active;
    }

    public synchronized void reset() {
        intervalCount = 0;
        nextInterval = 0;
        resetJump();
        hasLastTick = false;
        lastTickNanos = 0;
        lastPeriodNanos = 0;
        reportedPeriodNanos = 0;
        lastSentNanos = 0;
        pendingPeriodNanos = 0;
        pendingSinceNanos = 0;
        active = false;
        MidiClockTempoMonitor.remove(this);
    }

    private void handleTempoJumpCandidate(long interval, long now) {
        if (jumpCount > 0) {
            long reference = median(jumpIntervals, jumpCount);
            if (!isWithinPercent(interval, reference, JUMP_CONSISTENCY_PERCENT)) {
                jumpCount = 0;
            }
        }
        jumpIntervals[jumpCount++] = interval;
        if (jumpCount < JUMP_CONFIRM_COUNT) {
            return;
        }
        long candidate = median(jumpIntervals, jumpCount);
        resetJump();
        if (candidate < NetworkTiming.MIN_CLOCK_TICK_PERIOD_NANOS
                || candidate > NetworkTiming.MAX_CLOCK_TICK_PERIOD_NANOS) {
            return;
        }
        // A sustained tempo change is adopted immediately, with a fresh median window.
        resetWindow();
        addInterval(candidate);
        lastPeriodNanos = candidate;
        pendingPeriodNanos = 0;
        sendState(true, candidate, now);
    }

    private static boolean isNearCurrentTempo(long interval, long reference) {
        return interval * 100L >= reference * NORMAL_LOW_PERCENT
                && interval * 100L <= reference * NORMAL_HIGH_PERCENT;
    }

    private static boolean isWithinPercent(long value, long reference, long percent) {
        long low = 100L - percent;
        long high = 100L + percent;
        return value * 100L >= reference * low && value * 100L <= reference * high;
    }

    private void addInterval(long interval) {
        intervals[nextInterval] = interval;
        nextInterval = (nextInterval + 1) % WINDOW_SIZE;
        if (intervalCount < WINDOW_SIZE) {
            intervalCount++;
        }
    }

    private void resetWindow() {
        intervalCount = 0;
        nextInterval = 0;
    }

    private void resetJump() {
        jumpCount = 0;
    }

    private long averagePeriod() {
        if (intervalCount == 0) {
            return 0;
        }
        long sum = 0;
        for (int i = 0; i < intervalCount; i++) {
            sum += intervals[i];
        }
        return sum / intervalCount;
    }

    private static long median(long[] values, int count) {
        if (count == 0) {
            return 0;
        }
        long[] sorted = Arrays.copyOf(values, count);
        Arrays.sort(sorted);
        return sorted[count / 2];
    }

    private boolean changedEnough(long period, long reference) {
        if (reference <= 0) {
            return true;
        }
        long threshold = Math.max(20_000L, reference / TEMPO_CHANGE_THRESHOLD_DIVISOR);
        return Math.abs(period - reference) > threshold;
    }

    private void sendState(boolean newActive, long period, long now) {
        active = newActive;
        reportedPeriodNanos = period;
        lastSentNanos = now;
        MidiClockTempoMonitor.update(this, newActive, period);
        try {
            sink.sendClockTempo(newActive, period);
        } catch (RuntimeException e) {
            log.debug("Unable to send MIDI clock tempo: {}", e.getMessage());
        }
    }

    private void checkTimeout() {
        try {
            synchronized (this) {
                if (!active || !hasLastTick) {
                    return;
                }
                long now = nanoClock.getAsLong();
                long timeout = Math.max(MIN_TIMEOUT_NANOS, lastPeriodNanos * 4);
                if (now - lastTickNanos > timeout) {
                    sendState(false, 0, now);
                } else if (lastPeriodNanos > 0 && now - lastSentNanos >= REFRESH_INTERVAL_NANOS) {
                    // Periodic refresh also recreates the clock state after a server/session restart.
                    sendState(true, lastPeriodNanos, now);
                }
            }
        } catch (RuntimeException e) {
            log.debug("MIDI clock tempo watchdog error: {}", e.getMessage());
        }
    }

    @Override
    public void close() {
        MidiClockTempoMonitor.remove(this);
        if (watchdog != null) {
            watchdog.cancel(false);
        }
        if (executor != null) {
            executor.shutdownNow();
        }
    }
}
