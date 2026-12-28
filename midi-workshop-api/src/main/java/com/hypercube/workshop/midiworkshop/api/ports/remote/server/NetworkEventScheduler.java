package com.hypercube.workshop.midiworkshop.api.ports.remote.server;

import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.PriorityQueue;
import java.util.concurrent.locks.Condition;
import java.util.concurrent.locks.ReentrantLock;
import java.util.function.Consumer;

/**
 * Single-thread event scheduler. Events are ordered by deadline then sequence, and drained in
 * batches so events with equal deadlines (delta zero: chords, SysEx macros) are emitted back to
 * back. Waiting is hybrid: a condition wait parks the thread until the spin window before the
 * next deadline, then the thread spins on {@link Thread#onSpinWait()} until the deadline.
 */
@Slf4j
final class NetworkEventScheduler implements AutoCloseable {
    private static final Comparator<NetworkPacket> ORDER = Comparator.comparingLong(NetworkPacket::targetNanos)
            .thenComparingLong(NetworkPacket::sequence)
            .thenComparingLong(packet -> packet.session() == null ? 0L : packet.session().getNetworkId());

    private final Object monitor = new Object();
    private final PriorityQueue<NetworkPacket> queue = new PriorityQueue<>(ORDER);
    private final Consumer<NetworkPacket> dispatcher;
    private final long spinWindowNanos;
    private volatile boolean running;
    private volatile long earliestDeadlineNanos = Long.MAX_VALUE;
    private Thread thread;

    NetworkEventScheduler(Consumer<NetworkPacket> dispatcher) {
        this(dispatcher, PreciseTiming.DEFAULT_SPIN_WINDOW_NANOS);
    }

    NetworkEventScheduler(Consumer<NetworkPacket> dispatcher, long spinWindowNanos) {
        this.dispatcher = dispatcher;
        this.spinWindowNanos = Math.max(0L, spinWindowNanos);
    }

    void start() {
        running = true;
        thread = new Thread(this::loop, "NetworkServer-EventScheduler");
        thread.setDaemon(true);
        thread.setPriority(Thread.MAX_PRIORITY);
        thread.start();
    }

    void schedule(NetworkPacket packet) {
        synchronized (monitor) {
            if (!running) {
                return;
            }
            queue.add(packet);
            if (packet.targetNanos() < earliestDeadlineNanos) {
                earliestDeadlineNanos = packet.targetNanos();
                monitor.notifyAll();
            }
        }
    }

    private void loop() {
        try {
            while (running) {
                NetworkPacket next;
                synchronized (monitor) {
                    while (running && queue.isEmpty()) {
                        monitor.wait();
                    }
                    if (!running) {
                        return;
                    }
                    next = queue.peek();
                    long remaining = next.targetNanos() - System.nanoTime();
                    if (remaining > spinWindowNanos) {
                        long waitNanos = remaining - spinWindowNanos;
                        long millis = waitNanos / 1_000_000L;
                        int nanos = (int) (waitNanos % 1_000_000L);
                        monitor.wait(millis, nanos);
                        continue;
                    }
                }
                long deadline = next.targetNanos();
                // Spin outside the lock until the deadline, aborting if a new earlier event arrives.
                while (running && System.nanoTime() < deadline) {
                    if (earliestDeadlineNanos < deadline) {
                        break;
                    }
                    Thread.onSpinWait();
                }
                if (!running) {
                    return;
                }
                if (earliestDeadlineNanos < deadline) {
                    continue;
                }
                List<NetworkPacket> due = new ArrayList<>();
                synchronized (monitor) {
                    long now = System.nanoTime();
                    while (!queue.isEmpty() && queue.peek().targetNanos() <= now) {
                        due.add(queue.poll());
                    }
                    earliestDeadlineNanos = queue.isEmpty() ? Long.MAX_VALUE : queue.peek().targetNanos();
                }
                for (NetworkPacket packet : due) {
                    try {
                        dispatcher.accept(packet);
                    } catch (RuntimeException e) {
                        log.error("Unexpected error dispatching scheduled MIDI event", e);
                    }
                }
            }
        } catch (InterruptedException e) {
            Thread.currentThread()
                    .interrupt();
        } finally {
            running = false;
        }
    }

    @Override
    public void close() {
        running = false;
        synchronized (monitor) {
            queue.clear();
            earliestDeadlineNanos = Long.MAX_VALUE;
            monitor.notifyAll();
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
    }
}
