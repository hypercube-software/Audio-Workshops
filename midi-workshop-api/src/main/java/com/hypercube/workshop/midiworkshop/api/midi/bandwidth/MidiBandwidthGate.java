package com.hypercube.workshop.midiworkshop.api.midi.bandwidth;

import com.hypercube.workshop.midiworkshop.api.CustomMidiEvent;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;

import java.util.List;
import java.util.function.Consumer;

/**
 * Rate-limits live MIDI controller traffic (Control Change and SysEx) sent to a single target.
 * <p>
 * The gate implements a paced budget: each sent byte costs {@code 1 / bandwidth} seconds of
 * budget. When the budget is exhausted, new messages are dropped and the latest one is kept
 * as a pending message. The service thread drains this pending message as soon as the budget
 * becomes available again.</p>
 * <p>A batch of messages produced by one controller event (for instance a 2-frame SysEx macro) is
 * kept atomic: either all frames are sent together or the whole batch is kept as the latest
 * pending value.</p>
 * <p>All time-based updates are done by {@link MidiBandwidthService#tick(long)}. Message sending
 * only checks and consumes the already computed budget.</p>
 */
@Slf4j
public final class MidiBandwidthGate {
    private static final double NANOS_PER_SECOND = 1_000_000_000.0;

    private final Object key;
    private final Object lock = new Object();
    /**
     * Remaining time debt in nanoseconds. Zero means a message can be sent now.
     */
    private double budgetNanos;
    /**
     * Latest batch dropped because the budget was exhausted.
     */
    private List<CustomMidiEvent> pendingEvents;
    @Getter
    private volatile int bytesPerSecond;
    private volatile Consumer<CustomMidiEvent> sender;

    MidiBandwidthGate(Object key, int bytesPerSecond, Consumer<CustomMidiEvent> sender) {
        this.key = key;
        this.bytesPerSecond = bytesPerSecond;
        this.sender = sender;
    }

    /**
     * Update the gate configuration. A bandwidth change resets the budget and forgets any
     * pending message so that the new rate takes effect immediately.
     */
    void configure(int bytesPerSecond, Consumer<CustomMidiEvent> sender) {
        synchronized (lock) {
            if (this.bytesPerSecond != bytesPerSecond) {
                this.bytesPerSecond = bytesPerSecond;
                budgetNanos = 0;
                pendingEvents = null;
            }
            this.sender = sender;
        }
    }

    /**
     * Send a message immediately if the budget allows it, otherwise drop it and remember it as
     * the latest pending message. Non-throttleable messages are always sent directly.
     */
    public void send(CustomMidiEvent event) {
        sendBatch(List.of(event));
    }

    /**
     * Send a batch of messages produced by one logical controller event. The batch is sent
     * atomically: when the budget is exhausted, the whole batch replaces the previous pending
     * batch and is replayed together once the budget returns.
     */
    public void sendBatch(List<CustomMidiEvent> events) {
        if (events.isEmpty()) {
            return;
        }
        List<CustomMidiEvent> batch = List.copyOf(events);
        if (batch.stream()
                .noneMatch(MidiBandwidthService::isThrottleable)) {
            batch.forEach(sender);
            return;
        }
        synchronized (lock) {
            if (budgetNanos <= 0) {
                // The newest batch supersedes any older dropped one.
                pendingEvents = null;
                sendNow(batch);
            } else {
                pendingEvents = batch;
                log.info("Dropped MIDI events {} for '{}' (bandwidth {} bytes/s)", batch.stream()
                        .map(CustomMidiEvent::getHexValuesSpaced)
                        .toList(), key, bytesPerSecond);
            }
        }
    }

    /**
     * Advance the gate clock. Only called by the {@link MidiBandwidthService} thread (or by
     * tests through the service).
     */
    void tick(long elapsedNanos) {
        if (elapsedNanos <= 0) {
            return;
        }
        synchronized (lock) {
            if (budgetNanos > 0) {
                budgetNanos = Math.max(0, budgetNanos - elapsedNanos);
            }
            if (pendingEvents != null && budgetNanos <= 0) {
                List<CustomMidiEvent> events = pendingEvents;
                pendingEvents = null;
                try {
                    sendNow(events);
                    log.debug("Re-sent dropped MIDI events {} for '{}' (bandwidth {} bytes/s)", events.stream()
                            .map(CustomMidiEvent::getHexValuesSpaced)
                            .toList(), key, bytesPerSecond);
                } catch (RuntimeException e) {
                    log.warn("Unable to re-send dropped MIDI events for '{}'", key, e);
                }
            }
        }
    }

    void clear() {
        synchronized (lock) {
            pendingEvents = null;
            budgetNanos = 0;
        }
    }

    private void sendNow(List<CustomMidiEvent> events) {
        charge(events);
        events.forEach(sender);
    }

    private void charge(List<CustomMidiEvent> events) {
        events.stream()
                .filter(MidiBandwidthService::isThrottleable)
                .forEach(event -> budgetNanos += event.getMessage()
                        .getLength() * NANOS_PER_SECOND / bytesPerSecond);
    }
}
