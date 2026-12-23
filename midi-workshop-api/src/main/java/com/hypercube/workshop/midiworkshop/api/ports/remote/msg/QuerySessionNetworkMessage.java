package com.hypercube.workshop.midiworkshop.api.ports.remote.msg;

import com.hypercube.workshop.midiworkshop.api.errors.MidiError;
import lombok.Getter;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

/**
 * TCP request sent by a client to discover the synthesizer scope of the active MPM remote
 * access session.
 * <p>This message has no {@code networkId}: it does not open a MIDI session, it only asks the
 * server which devices are granted to the client. The server answers with a single
 * {@link SessionConfigNetworkMessage} on the same connection and closes it.</p>
 */
@Getter
public class QuerySessionNetworkMessage extends NetworkMessage {
    private int version = SessionConfigNetworkMessage.PROTOCOL_VERSION;
    private String password;
    private String sessionName;

    public QuerySessionNetworkMessage(NetWorkMessageOrigin origin, String password, String sessionName) {
        super(origin, NetworkMessageType.QUERY_SESSION, 0L);
        this.password = password;
        this.sessionName = sessionName;
    }

    QuerySessionNetworkMessage(NetWorkMessageOrigin origin) {
        super(origin, NetworkMessageType.QUERY_SESSION, 0L);
    }

    @Override
    public void serialize(OutputStream out) {
        try {
            serializeHeader(out);
            writeInt8(out, version);
            writeString(out, password);
            writeString(out, sessionName);
        } catch (IOException e) {
            throw new MidiError(e);
        }
    }

    @Override
    protected void completeDeserialize(InputStream in) throws IOException {
        super.completeDeserialize(in);
        version = readInt8(in);
        password = readString(in);
        sessionName = readString(in);
    }
}
