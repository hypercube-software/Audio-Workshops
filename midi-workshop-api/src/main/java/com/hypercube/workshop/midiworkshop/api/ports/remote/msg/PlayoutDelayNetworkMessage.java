package com.hypercube.workshop.midiworkshop.api.ports.remote.msg;

import com.hypercube.workshop.midiworkshop.api.errors.MidiError;
import lombok.Getter;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

/**
 * Server notification of the MIDI playout delay applied to a remote session.
 */
@Getter
public class PlayoutDelayNetworkMessage extends NetworkMessage {
    private long delayMs;

    public PlayoutDelayNetworkMessage(NetWorkMessageOrigin origin, long networkId, long delayMs) {
        super(origin, NetworkMessageType.PLAYOUT_DELAY, networkId);
        this.delayMs = Math.max(0L, delayMs);
    }

    PlayoutDelayNetworkMessage(NetWorkMessageOrigin origin, long networkId) {
        super(origin, NetworkMessageType.PLAYOUT_DELAY, networkId);
    }

    @Override
    public void serialize(OutputStream out) {
        try {
            serializeHeader(out);
            writeInt32(out, delayMs);
        } catch (IOException e) {
            throw new MidiError(e);
        }
    }

    @Override
    protected void completeDeserialize(InputStream in) throws IOException {
        super.completeDeserialize(in);
        delayMs = readInt32(in);
    }
}
