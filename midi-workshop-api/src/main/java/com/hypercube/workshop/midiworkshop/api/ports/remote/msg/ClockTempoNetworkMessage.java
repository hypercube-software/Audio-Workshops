package com.hypercube.workshop.midiworkshop.api.ports.remote.msg;

import com.hypercube.workshop.midiworkshop.api.errors.MidiError;
import lombok.Getter;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

/**
 * Protocol-only message transporting the MIDI clock state observed by the client.
 * <p>The client measures the period of the incoming MIDI clock (F8) messages and sends this
 * message when the tempo starts, changes, or stops. The server regenerates the F8 ticks locally
 * from {@code tickPeriodNanos}; raw F8 events are never forwarded on the network.</p>
 * <p>{@code clockSequence} is a monotonic identifier used to ignore stale copies arriving
 * through the slower transport path (UDP and TCP both carry the message).</p>
 */
@Getter
public class ClockTempoNetworkMessage extends NetworkMessage {
    private long clockSequence;
    private boolean active;
    private long tickPeriodNanos;

    public ClockTempoNetworkMessage(NetWorkMessageOrigin origin, long networkId, long clockSequence,
                                    boolean active, long tickPeriodNanos) {
        super(origin, NetworkMessageType.CLOCK_TEMPO, networkId);
        this.clockSequence = clockSequence & 0xFFFFFFFFL;
        this.active = active;
        this.tickPeriodNanos = tickPeriodNanos & 0xFFFFFFFFL;
    }

    ClockTempoNetworkMessage(NetWorkMessageOrigin origin, long networkId) {
        super(origin, NetworkMessageType.CLOCK_TEMPO, networkId);
    }

    @Override
    public void serialize(OutputStream out) {
        try {
            serializeHeader(out);
            writeInt32(out, clockSequence);
            writeInt8(out, active ? 1 : 0);
            writeInt32(out, tickPeriodNanos);
        } catch (IOException e) {
            throw new MidiError(e);
        }
    }

    @Override
    protected void completeDeserialize(InputStream in) throws IOException {
        super.completeDeserialize(in);
        clockSequence = readInt32(in);
        active = readInt8(in) != 0;
        tickPeriodNanos = readInt32(in);
    }
}
