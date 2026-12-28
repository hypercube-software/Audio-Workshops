package com.hypercube.workshop.midiworkshop.api.ports.remote;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

/**
 * Application-wide view of the MIDI clock tempo currently received by a client tracker or
 * synthesized by a server clock. The UI status bar subscribes to this monitor; sources are
 * identified by their tracker/clock instance and removed as soon as they stop.
 */
public final class MidiClockTempoMonitor {
    public record Tempo(double bpm, long periodNanos) {
    }

    private static final Object LOCK = new Object();
    private static final Map<Object, Tempo> activeSources = new LinkedHashMap<>();
    private static final List<Consumer<Optional<Tempo>>> listeners = new CopyOnWriteArrayList<>();
    private static volatile Tempo current;

    private MidiClockTempoMonitor() {
    }

    /**
     * Publish the state of one clock source. Inactive or out-of-range states remove the source.
     */
    public static void update(Object source, boolean active, long tickPeriodNanos) {
        Tempo changed;
        synchronized (LOCK) {
            boolean valid = tickPeriodNanos >= NetworkTiming.MIN_CLOCK_TICK_PERIOD_NANOS
                    && tickPeriodNanos <= NetworkTiming.MAX_CLOCK_TICK_PERIOD_NANOS;
            if (active && valid) {
                Tempo tempo = new Tempo(60_000_000_000.0 / (24.0 * tickPeriodNanos), tickPeriodNanos);
                activeSources.put(source, tempo);
            } else {
                activeSources.remove(source);
            }
            Tempo next = activeSources.isEmpty() ? null : activeSources.values()
                    .iterator()
                    .next();
            if (Objects.equals(next, current)) {
                return;
            }
            current = next;
            changed = next;
        }
        notifyListeners(Optional.ofNullable(changed));
    }

    public static void remove(Object source) {
        update(source, false, 0L);
    }

    public static Optional<Tempo> current() {
        return Optional.ofNullable(current);
    }

    /**
     * Subscribe and immediately receive the current value.
     */
    public static void addListener(Consumer<Optional<Tempo>> listener) {
        if (listener == null) {
            return;
        }
        listeners.add(listener);
        listener.accept(current());
    }

    public static void removeListener(Consumer<Optional<Tempo>> listener) {
        listeners.remove(listener);
    }

    public static void reset() {
        boolean wasSet;
        synchronized (LOCK) {
            wasSet = current != null;
            activeSources.clear();
            current = null;
        }
        if (wasSet) {
            notifyListeners(Optional.empty());
        }
    }

    private static void notifyListeners(Optional<Tempo> value) {
        for (Consumer<Optional<Tempo>> listener : listeners) {
            try {
                listener.accept(value);
            } catch (RuntimeException ignored) {
                // UI listeners must never break the MIDI clock path.
            }
        }
    }
}
