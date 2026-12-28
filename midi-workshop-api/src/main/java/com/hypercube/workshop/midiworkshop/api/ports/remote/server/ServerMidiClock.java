package com.hypercube.workshop.midiworkshop.api.ports.remote.server;

import com.hypercube.workshop.midiworkshop.api.ports.remote.MidiClockTempoMonitor;
import com.hypercube.workshop.midiworkshop.api.ports.remote.NetworkTiming;
import lombok.extern.slf4j.Slf4j;

/**
 * Server-side MIDI clock generator. The client sends the measured tempo and transport state;
 * this class emits the F8 ticks locally on the device port using absolute deadlines, so the
 * remote clock is no longer subject to network jitter.
 * <p>Tempo changes keep the phase: the next tick deadline is only changed when the clock is
 * restarted from an inactive state.</p>
 */
@Slf4j
public final class ServerMidiClock implements AutoCloseable {
    private static final long MIN_PERIOD_NANOS = NetworkTiming.MIN_CLOCK_TICK_PERIOD_NANOS;
    private static final long MAX_PERIOD_NANOS = NetworkTiming.MAX_CLOCK_TICK_PERIOD_NANOS;

    private final Runnable tickSender;
    private final long spinWindowNanos;
    private final Object lock = new Object();
    private volatile boolean closed;
    private volatile boolean active;
    private volatile long periodNanos;
    private volatile long nextTickDeadlineNanos;
    private Thread thread;

    public ServerMidiClock(String name, Runnable tickSender) {
        this(name, tickSender, PreciseTiming.DEFAULT_SPIN_WINDOW_NANOS);
    }

    ServerMidiClock(String name, Runnable tickSender, long spinWindowNanos) {
        this.tickSender = tickSender;
        this.spinWindowNanos = Math.max(0L, spinWindowNanos);
        this.thread = new Thread(this::loop, "NetworkServer-MidiClock-" + name);
        thread.setDaemon(true);
        thread.setPriority(Thread.MAX_PRIORITY);
        thread.start();
    }

    /**
     * Apply a clock state received from the client.
     *
     * @param active          true to generate ticks, false to stop generating them
     * @param tickPeriodNanos period between ticks in nanoseconds; ignored when invalid
     */
    public void applyState(boolean active, long tickPeriodNanos) {
        synchronized (lock) {
            if (closed) {
                return;
            }
            if (tickPeriodNanos >= MIN_PERIOD_NANOS && tickPeriodNanos <= MAX_PERIOD_NANOS) {
                periodNanos = tickPeriodNanos;
            }
            if (active && periodNanos > 0) {
                if (!this.active) {
                    this.active = true;
                    nextTickDeadlineNanos = System.nanoTime();
                }
            } else {
                this.active = false;
            }
            MidiClockTempoMonitor.update(this, this.active, periodNanos);
            lock.notifyAll();
        }
    }

    public boolean isActive() {
        return active;
    }

    private void loop() {
        try {
            while (!closed) {
                long deadline = awaitNextDeadline();
                if (deadline == 0L) {
                    return;
                }
                // Final approach: spin outside the lock without starving control updates.
                while (!closed && active && System.nanoTime() < deadline) {
                    Thread.onSpinWait();
                }
                if (closed || !active) {
                    continue;
                }
                synchronized (lock) {
                    if (nextTickDeadlineNanos != deadline) {
                        continue;
                    }
                }
                if (System.nanoTime() < deadline) {
                    continue;
                }
                try {
                    tickSender.run();
                } catch (RuntimeException e) {
                    log.debug("Unable to send MIDI clock tick: {}", e.getMessage());
                }
                advanceDeadline(deadline);
            }
        } catch (InterruptedException e) {
            Thread.currentThread()
                    .interrupt();
        }
    }

    /**
     * @return the next tick deadline, or 0 when the clock is closed
     */
    private long awaitNextDeadline() throws InterruptedException {
        synchronized (lock) {
            while (true) {
                while (!closed && !active) {
                    lock.wait();
                }
                if (closed) {
                    return 0L;
                }
                long deadline = nextTickDeadlineNanos;
                long remaining = deadline - System.nanoTime();
                if (remaining <= spinWindowNanos) {
                    return deadline;
                }
                long waitNanos = remaining - spinWindowNanos;
                lock.wait(waitNanos / 1_000_000L, (int) (waitNanos % 1_000_000L));
            }
        }
    }

    private void advanceDeadline(long currentDeadline) {
        synchronized (lock) {
            if (nextTickDeadlineNanos != currentDeadline) {
                return;
            }
            long now = System.nanoTime();
            long period = periodNanos;
            if (now - currentDeadline > period) {
                // More than one tick late: resynchronize instead of emitting a burst of missed ticks.
                nextTickDeadlineNanos = now + period;
            } else {
                nextTickDeadlineNanos = currentDeadline + period;
            }
        }
    }

    @Override
    public void close() {
        MidiClockTempoMonitor.remove(this);
        closed = true;
        active = false;
        synchronized (lock) {
            lock.notifyAll();
        }
        Thread current = thread;
        if (current != null && current != Thread.currentThread()) {
            current.interrupt();
            try {
                current.join(1000);
            } catch (InterruptedException e) {
                Thread.currentThread()
                        .interrupt();
            }
        }
        thread = null;
    }
}
