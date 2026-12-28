package com.hypercube.workshop.midiworkshop.api.ports.remote.server;

import com.hypercube.workshop.midiworkshop.api.ports.remote.msg.NetWorkMessageOrigin;
import com.hypercube.workshop.midiworkshop.api.ports.remote.msg.NetworkMessage;
import com.hypercube.workshop.midiworkshop.api.ports.remote.msg.PingNetworkMessage;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;

/**
 * Short Ping/Pong probe sent when a session opens to choose the automatic MIDI playout delay.
 * The server measures round-trip times on the existing connection; the spread between the
 * fastest and slowest RTT estimates the network jitter to absorb, plus a small safety margin.
 * The probe only runs before the first MIDI event anchors the session timeline; otherwise the
 * session keeps its fallback/local delay.
 */
final class PlayoutDelayProbe {
    static final int PING_COUNT = 8;
    static final long PING_INTERVAL_MS = 20L;
    static final long PROBE_TIMEOUT_MS = PING_COUNT * PING_INTERVAL_MS + 120L;
    static final long MARGIN_MS = 20L;
    static final long MIN_DELAY_MS = 20L;
    static final long MAX_DELAY_MS = 300L;

    private final long networkId;
    private final Consumer<NetworkMessage> sender;
    private final Consumer<Long> onDelayMs;
    private final ScheduledExecutorService scheduler;
    private final Map<Long, Long> sentAtNanos = new ConcurrentHashMap<>();
    private final List<Long> rttsNanos = Collections.synchronizedList(new ArrayList<>());
    private final AtomicBoolean finished = new AtomicBoolean();
    private long nextPingId = 1;
    private int sentCount;
    private volatile ScheduledFuture<?> intervalTask;
    private volatile ScheduledFuture<?> timeoutTask;

    PlayoutDelayProbe(long networkId, Consumer<NetworkMessage> sender, Consumer<Long> onDelayMs,
                      ScheduledExecutorService scheduler) {
        this.networkId = networkId;
        this.sender = sender;
        this.onDelayMs = onDelayMs;
        this.scheduler = scheduler;
    }

    void start() {
        timeoutTask = scheduler.schedule(this::finish, PROBE_TIMEOUT_MS, TimeUnit.MILLISECONDS);
        intervalTask = scheduler.scheduleAtFixedRate(this::sendPing, 0L, PING_INTERVAL_MS, TimeUnit.MILLISECONDS);
    }

    void onPong(long pingId, long nowNanos) {
        Long sentAt = sentAtNanos.remove(pingId);
        if (sentAt == null || finished.get()) {
            return;
        }
        rttsNanos.add(Math.max(0L, nowNanos - sentAt));
        synchronized (this) {
            if (sentCount >= PING_COUNT && rttsNanos.size() >= PING_COUNT) {
                finish();
            }
        }
    }

    void cancel() {
        finished.set(true);
        cancelTasks();
    }

    private synchronized void sendPing() {
        if (finished.get() || sentCount >= PING_COUNT) {
            cancelInterval();
            return;
        }
        long pingId = nextPingId++;
        sentAtNanos.put(pingId, System.nanoTime());
        sentCount++;
        try {
            sender.accept(new PingNetworkMessage(NetWorkMessageOrigin.TCP, networkId, pingId));
        } catch (RuntimeException e) {
            // The connection is responsible for its own failure handling; the probe falls back.
            cancel();
        }
    }

    private void finish() {
        if (!finished.compareAndSet(false, true)) {
            return;
        }
        cancelTasks();
        long delayMs = computeDelayMs(rttsNanos);
        try {
            onDelayMs.accept(delayMs);
        } catch (RuntimeException ignored) {
            // The session may have been closed while the probe was running.
        }
    }

    private void cancelTasks() {
        ScheduledFuture<?> interval = intervalTask;
        if (interval != null) {
            interval.cancel(false);
        }
        ScheduledFuture<?> timeout = timeoutTask;
        if (timeout != null) {
            timeout.cancel(false);
        }
    }

    private void cancelInterval() {
        ScheduledFuture<?> interval = intervalTask;
        if (interval != null) {
            interval.cancel(false);
        }
    }

    /**
     * Compute the playout delay in milliseconds from observed RTT samples:
     * safety margin + RTT spread, clamped to a reasonable range. With no sample, return the
     * fallback delay.
     */
    static long computeDelayMs(List<Long> rttsNanos) {
        if (rttsNanos == null || rttsNanos.isEmpty()) {
            return NetworkServer.DEFAULT_FALLBACK_PLAYOUT_DELAY_MS;
        }
        List<Long> sorted;
        synchronized (rttsNanos) {
            sorted = new ArrayList<>(rttsNanos);
        }
        Collections.sort(sorted);
        long min = sorted.getFirst();
        long max = sorted.getLast();
        long jitterMs = (max - min + 999_999L) / 1_000_000L;
        long delay = MARGIN_MS + jitterMs;
        return Math.max(MIN_DELAY_MS, Math.min(MAX_DELAY_MS, delay));
    }
}
