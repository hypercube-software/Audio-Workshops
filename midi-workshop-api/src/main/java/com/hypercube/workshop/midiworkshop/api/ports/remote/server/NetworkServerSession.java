package com.hypercube.workshop.midiworkshop.api.ports.remote.server;

import com.hypercube.workshop.midiworkshop.api.ports.local.in.MidiInPort;
import com.hypercube.workshop.midiworkshop.api.ports.remote.NetworkTiming;
import com.hypercube.workshop.midiworkshop.api.ports.remote.msg.NetWorkMessageOrigin;
import lombok.Getter;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;

import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;

/**
 * A network session is bound to a specific device.
 * <p>Incoming MIDI events are deduplicated by sequence and scheduled by timestamp rather than
 * delivered in strict packet order: a missing UDP datagram no longer blocks the following
 * events. The session also keeps the MIDI clock state learned from the client.</p>
 */
@Getter
@Slf4j
public final class NetworkServerSession {
    /**
     * Connection carrying this session
     */
    private final NetworkConnection connection;
    /**
     * Which device is bound to this session
     */
    private final long networkId;
    /**
     * Password generation used when this session was opened. The session is expired as soon as the
     * server password changes.
     */
    private final long authGeneration;
    private final SequenceWindow receivedSequences = new SequenceWindow();
    private final AtomicLong nextSentSequence = new AtomicLong();
    /**
     * Listen also the real device and send back to the network
     */
    @Setter
    private MidiInPort hardwareMidiInPort;
    /**
     * The listener attached to the hardware device
     */
    @Setter
    private com.hypercube.workshop.midiworkshop.api.listener.MidiListener hardwareMidiListener;

    private boolean anchored;
    private long anchorTimestampTicks;
    private long anchorLocalNanos;
    private long lastDispatchedTargetNanos = Long.MIN_VALUE;
    private long lastDispatchedSequence = -1;

    private long lastClockSequence = -1;
    /**
     * Last tempo observed from the client F8 stream, in nanoseconds per tick. It survives clock
     * inactivity so a later transport Start/Continue can resume the clock at that tempo.
     */
    private volatile long lastClockTempoNanos;
    private volatile boolean clockActive;
    /**
     * Automatic playout delay computed by the Ping/Pong probe, or -1 while not measured yet.
     */
    private volatile long autoPlayoutDelayNanos = -1L;

    public NetworkServerSession(NetworkConnection connection, long networkId, MidiInPort hardwareMidiInPort) {
        this(connection, networkId, hardwareMidiInPort, 0);
    }

    public NetworkServerSession(NetworkConnection connection, long networkId, MidiInPort hardwareMidiInPort, long authGeneration) {
        this.connection = connection;
        this.networkId = networkId;
        this.hardwareMidiInPort = hardwareMidiInPort;
        this.authGeneration = authGeneration;
    }

    public long getNextSentSequence() {
        return NetworkTiming.unsigned32(nextSentSequence.getAndIncrement());
    }

    public void setAutoPlayoutDelayNanos(long delayNanos) {
        this.autoPlayoutDelayNanos = Math.max(0L, delayNanos);
    }

    public long effectivePlayoutDelayNanos(long fallbackNanos) {
        long measured = autoPlayoutDelayNanos;
        return measured >= 0L ? measured : fallbackNanos;
    }

    /**
     * Validate and timestamp an incoming MIDI event.
     * <p>Duplicates are rejected. The first event anchors the client timestamp domain on the
     * local clock ({@code now + playoutDelay}). Later events are mapped from their timestamp
     * deltas, so network jitter is absorbed by the playout delay. Stale events already overtaken
     * by a dispatched event are discarded, except note-offs which are always forwarded to avoid
     * stuck notes.</p>
     */
    public synchronized Optional<NetworkPacket> acceptMidiPacket(NetWorkMessageOrigin origin, long timestampTicks,
                                                               long sequence, byte[] payload, long nowNanos,
                                                               long playoutDelayNanos, long maxLatenessNanos) {
        if (!receivedSequences.accept(sequence)) {
            log.debug("Drop duplicate MIDI sequence {} from {} for session {}", sequence, origin, "%08X".formatted(networkId));
            return Optional.empty();
        }
        if (!anchored) {
            anchored = true;
            anchorTimestampTicks = NetworkTiming.unsigned32(timestampTicks);
            anchorLocalNanos = nowNanos + playoutDelayNanos;
            log.debug("Anchor session {} at controller time {} with {} ms playout delay",
                    "%08X".formatted(networkId), anchorTimestampTicks, playoutDelayNanos / 1_000_000L);
        }
        long deltaTicks = NetworkTiming.signedDelta(timestampTicks, anchorTimestampTicks);
        long targetNanos = anchorLocalNanos + deltaTicks * NetworkTiming.TICK_NANOS;
        boolean noteOff = isNoteOff(payload);
        if (lastDispatchedSequence != -1 && isBefore(targetNanos, sequence, lastDispatchedTargetNanos, lastDispatchedSequence)) {
            if (!noteOff) {
                log.debug("Drop late MIDI sequence {} overtaken by sequence {} for session {}",
                        sequence, lastDispatchedSequence, "%08X".formatted(networkId));
                return Optional.empty();
            }
            targetNanos = nowNanos;
        }
        if (targetNanos < nowNanos - maxLatenessNanos) {
            if (!noteOff) {
                log.debug("Drop MIDI sequence {} late by {} ms for session {}", sequence,
                        (nowNanos - targetNanos) / 1_000_000L, "%08X".formatted(networkId));
                return Optional.empty();
            }
            targetNanos = nowNanos;
        }
        if (targetNanos < nowNanos) {
            targetNanos = nowNanos;
        }
        return Optional.of(new NetworkPacket(this, targetNanos, NetworkTiming.unsigned32(sequence), timestampTicks, payload));
    }

    public synchronized void markDispatched(long targetNanos, long sequence) {
        if (lastDispatchedSequence == -1
                || targetNanos > lastDispatchedTargetNanos
                || (targetNanos == lastDispatchedTargetNanos && NetworkTiming.signedDelta(sequence, lastDispatchedSequence) >= 0)) {
            lastDispatchedTargetNanos = targetNanos;
            lastDispatchedSequence = sequence;
        }
    }

    /**
     * Accept a clock state update if its sequence is newer than the last one. Older copies (from
     * the slower transport path or duplicated over UDP/TCP) are ignored.
     *
     * @return true when the state was accepted
     */
    public synchronized boolean acceptClockState(long clockSequence, boolean active, long tickPeriodNanos) {
        if (lastClockSequence != -1 && NetworkTiming.signedDelta(clockSequence, lastClockSequence) <= 0) {
            return false;
        }
        if (tickPeriodNanos > 0 && (tickPeriodNanos < NetworkTiming.MIN_CLOCK_TICK_PERIOD_NANOS
                || tickPeriodNanos > NetworkTiming.MAX_CLOCK_TICK_PERIOD_NANOS)) {
            log.warn("Ignore out-of-range MIDI clock period {} ns for session {}",
                    tickPeriodNanos, "%08X".formatted(networkId));
            return false;
        }
        lastClockSequence = NetworkTiming.unsigned32(clockSequence);
        if (tickPeriodNanos > 0) {
            lastClockTempoNanos = tickPeriodNanos;
        }
        clockActive = active && lastClockTempoNanos > 0;
        return true;
    }

    public boolean hasKnownClockTempo() {
        return lastClockTempoNanos > 0;
    }

    /**
     * Restart the clock at the last known tempo without changing the clock sequence, used when a
     * transport Start/Continue arrives after a clock silence.
     */
    public synchronized void activateLastClockTempo() {
        if (lastClockTempoNanos > 0) {
            clockActive = true;
        }
    }

    private static boolean isBefore(long targetNanos, long sequence, long referenceTargetNanos, long referenceSequence) {
        if (targetNanos < referenceTargetNanos) {
            return true;
        }
        return targetNanos == referenceTargetNanos && NetworkTiming.signedDelta(sequence, referenceSequence) < 0;
    }

    private static boolean isNoteOff(byte[] payload) {
        if (payload == null || payload.length < 1) {
            return false;
        }
        int status = payload[0] & 0xF0;
        if (status == 0x80) {
            return true;
        }
        if (status == 0x90 && payload.length >= 3 && (payload[2] & 0x7F) == 0) {
            return true;
        }
        return status == 0xB0 && payload.length >= 3 && ((payload[1] & 0x7F) == 120 || (payload[1] & 0x7F) == 123);
    }
}
