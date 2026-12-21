package com.hypercube.workshop.midiworkshop.api.midi.bandwidth;

import com.hypercube.workshop.midiworkshop.api.CustomMidiEvent;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.sound.midi.MidiMessage;
import javax.sound.midi.ShortMessage;
import javax.sound.midi.SysexMessage;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import java.util.function.LongSupplier;

/**
 * Central bandwidth service for live MIDI traffic sent to hardware devices.
 * <p>
 * A single daemon thread advances the paced budget of every registered gate using elapsed
 * monotonic time. Callers never compute a throughput from message arrival times: they only
 * consume the budget exposed by their {@link MidiBandwidthGate}. When a message is dropped,
 * the gate remembers the latest one and the service thread replays it once the budget is
 * available again.</p>
 * <p>This service does not send anything by itself. Applications choose which traffic goes
 * through a gate; in MPM this is only the live controller traffic produced by the router
 * (CC, NRPN, RPN and parameter SysEx). Dumps and patch transfers are not throttled.</p>
 */
@Service
@Slf4j
public class MidiBandwidthService {
    public static final long DEFAULT_TICK_INTERVAL_MS = 10;

    private final ConcurrentHashMap<Object, MidiBandwidthGate> gates = new ConcurrentHashMap<>();
    private final LongSupplier nanoClock;
    private final long tickIntervalMs;
    /**
     * Tests disable auto-start so they can tick the service manually with a fake clock.
     */
    private final boolean autoStart;
    private final Object lifecycleLock = new Object();
    private ScheduledExecutorService scheduler;
    private volatile long lastTickNanos;

    public MidiBandwidthService() {
        this(System::nanoTime, DEFAULT_TICK_INTERVAL_MS, true);
    }

    MidiBandwidthService(LongSupplier nanoClock, long tickIntervalMs, boolean autoStart) {
        this.nanoClock = nanoClock;
        this.tickIntervalMs = tickIntervalMs;
        this.autoStart = autoStart;
    }

    @PostConstruct
    public void start() {
        synchronized (lifecycleLock) {
            if (scheduler != null) {
                return;
            }
            lastTickNanos = nanoClock.getAsLong();
            scheduler = Executors.newSingleThreadScheduledExecutor(runnable -> {
                Thread thread = new Thread(runnable, "MidiBandwidthService");
                thread.setDaemon(true);
                return thread;
            });
            scheduler.scheduleAtFixedRate(this::runTick, tickIntervalMs, tickIntervalMs, TimeUnit.MILLISECONDS);
        }
    }

    @PreDestroy
    public void stop() {
        synchronized (lifecycleLock) {
            if (scheduler != null) {
                scheduler.shutdownNow();
                scheduler = null;
            }
        }
    }

    /**
     * Return the gate attached to {@code key}, creating it if needed. Calling this method with
     * a new bandwidth reconfigures the existing gate and resets its pending message.
     */
    public MidiBandwidthGate getOrCreateGate(Object key, int bytesPerSecond, Consumer<CustomMidiEvent> sender) {
        Objects.requireNonNull(key, "key");
        Objects.requireNonNull(sender, "sender");
        if (bytesPerSecond <= 0) {
            throw new IllegalArgumentException("bytesPerSecond must be greater than 0");
        }
        if (autoStart) {
            start();
        }
        return gates.compute(key, (mapKey, existing) -> {
            if (existing == null) {
                return new MidiBandwidthGate(mapKey, bytesPerSecond, sender);
            }
            existing.configure(bytesPerSecond, sender);
            return existing;
        });
    }

    /**
     * Remove the gate attached to {@code key} and forget its pending message.
     */
    public void removeGate(Object key) {
        if (key == null) {
            return;
        }
        MidiBandwidthGate gate = gates.remove(key);
        if (gate != null) {
            gate.clear();
        }
    }

    public int getGateCount() {
        return gates.size();
    }

    /**
     * Only Control Change (including NRPN/RPN) and SysEx messages are rate-limited.
     */
    public static boolean isThrottleable(CustomMidiEvent event) {
        if (event == null || event.getMessage() == null) {
            return false;
        }
        MidiMessage message = event.getMessage();
        if (message instanceof SysexMessage) {
            return true;
        }
        return message instanceof ShortMessage shortMessage
                && shortMessage.getCommand() == ShortMessage.CONTROL_CHANGE;
    }

    private void runTick() {
        try {
            long now = nanoClock.getAsLong();
            long elapsedNanos = now - lastTickNanos;
            lastTickNanos = now;
            tick(elapsedNanos);
        } catch (RuntimeException e) {
            // Never let an unexpected error kill the scheduled ticker.
            log.error("Unexpected error while updating MIDI bandwidth budgets", e);
        }
    }

    void tick(long elapsedNanos) {
        if (elapsedNanos <= 0) {
            return;
        }
        gates.values()
                .forEach(gate -> gate.tick(elapsedNanos));
    }
}
