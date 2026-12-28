package com.hypercube.workshop.midiworkshop.api.ports.remote.msg;

import com.hypercube.workshop.midiworkshop.api.CustomMidiEvent;
import com.hypercube.workshop.midiworkshop.api.errors.MidiError;
import com.hypercube.workshop.midiworkshop.api.ports.local.out.MidiOutPort;
import com.hypercube.workshop.midiworkshop.api.sysex.util.MidiEventBuilder;
import lombok.Getter;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

/**
 * MIDI event carried by the remote protocol.
 * <p>{@code timestampTicks} is the cumulative elapsed time since the start of the client session,
 * in 100 microsecond ticks. {@code sequence} is a monotonically increasing identifier used to
 * preserve the emission order (including events with equal timestamps) and to discard duplicates
 * received over both UDP and TCP.</p>
 */
@Getter
public class MidiNetworkMessage extends NetworkMessage {
    private CustomMidiEvent event;
    private long timestampTicks;
    private long sequence;

    public MidiNetworkMessage(NetWorkMessageOrigin origin, long networkId, long timestampTicks, long sequence, CustomMidiEvent event) {
        super(origin, NetworkMessageType.MIDI_EVENT, networkId);
        this.timestampTicks = timestampTicks & 0xFFFFFFFFL;
        this.sequence = sequence & 0xFFFFFFFFL;
        this.event = event;
    }

    MidiNetworkMessage(NetWorkMessageOrigin origin, long networkId) {
        super(origin, NetworkMessageType.MIDI_EVENT, networkId);
    }

    @Override
    public void serialize(OutputStream out) {
        try {
            serializeHeader(out);
            byte[] data = event.getMessage()
                    .getMessage();
            int size = event.getMessage()
                    .getLength();
            writeInt32(out, timestampTicks);
            writeInt32(out, sequence);
            writeInt16(out, size);
            out.write(data, 0, size);
        } catch (IOException e) {
            throw new MidiError(e);
        }
    }

    @Override
    protected void completeDeserialize(InputStream in) throws IOException {
        super.completeDeserialize(in);
        timestampTicks = readInt32(in);
        sequence = readInt32(in);
        int size = readInt16(in);
        byte[] data = in.readNBytes(size);
        if (data.length != size) {
            throw new IOException("Connection lost while reading MIDI payload");
        }
        event = MidiEventBuilder.forgeCustomMidiEvent(data, MidiOutPort.NO_TIME_STAMP);
    }
}
