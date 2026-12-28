package com.hypercube.workshop.midiworkshop.api.ports.remote.msg;

import com.hypercube.workshop.midiworkshop.api.errors.MidiError;
import lombok.Getter;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

/**
 * Server-to-client probe used to measure round-trip time and its jitter before a session starts
 * playing. The client echoes the ping id in a {@link PongNetworkMessage}.
 */
@Getter
public class PingNetworkMessage extends NetworkMessage {
    private long pingId;

    public PingNetworkMessage(NetWorkMessageOrigin origin, long networkId, long pingId) {
        super(origin, NetworkMessageType.PING, networkId);
        this.pingId = pingId & 0xFFFFFFFFL;
    }

    PingNetworkMessage(NetWorkMessageOrigin origin, long networkId) {
        super(origin, NetworkMessageType.PING, networkId);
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
