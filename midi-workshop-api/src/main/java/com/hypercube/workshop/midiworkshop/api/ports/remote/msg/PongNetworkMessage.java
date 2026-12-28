package com.hypercube.workshop.midiworkshop.api.ports.remote.msg;

import com.hypercube.workshop.midiworkshop.api.errors.MidiError;
import lombok.Getter;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

/**
 * Client response to a {@link PingNetworkMessage}, carrying the same ping id.
 */
@Getter
public class PongNetworkMessage extends NetworkMessage {
    private long pingId;

    public PongNetworkMessage(NetWorkMessageOrigin origin, long networkId, long pingId) {
        super(origin, NetworkMessageType.PONG, networkId);
        this.pingId = pingId & 0xFFFFFFFFL;
    }

    PongNetworkMessage(NetWorkMessageOrigin origin, long networkId) {
        super(origin, NetworkMessageType.PONG, networkId);
    }

    @Override
    public void serialize(OutputStream out) {
        try {
            serializeHeader(out);
            writeInt32(out, pingId);
        } catch (IOException e) {
            throw new MidiError(e);
        }
    }

    @Override
    protected void completeDeserialize(InputStream in) throws IOException {
        super.completeDeserialize(in);
        pingId = readInt32(in);
    }
}
