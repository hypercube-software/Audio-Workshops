package com.hypercube.workshop.midiworkshop.api.ports.remote.msg;

import com.hypercube.workshop.midiworkshop.api.errors.MidiError;
import lombok.Getter;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;

/**
 * Opens a network session. When the server requires authentication, the password is sent in
 * clear text, once, with this message. MIDI messages never carry it again, which keeps the
 * per-message overhead at zero.
 */
@Getter
public class OpenSesssionNetworkMessage extends NetworkMessage {
    private String password;

    public OpenSesssionNetworkMessage(NetWorkMessageOrigin origin, long networkId) {
        this(origin, networkId, null);
    }

    public OpenSesssionNetworkMessage(NetWorkMessageOrigin origin, long networkId, String password) {
        super(origin, NetworkMessageType.OPEN_SESSION, networkId);
        this.password = password;
    }

    @Override
    public void serialize(OutputStream out) {
        try {
            serializeHeader(out);
            byte[] payload = password == null ? new byte[0] : password.getBytes(StandardCharsets.UTF_8);
            writeInt16(out, payload.length);
            out.write(payload);
        } catch (IOException e) {
            throw new MidiError(e);
        }
    }

    @Override
    protected void completeDeserialize(InputStream in) throws IOException {
        super.completeDeserialize(in);
        int size = readInt16(in);
        password = size == 0 ? null : new String(in.readNBytes(size), StandardCharsets.UTF_8);
    }
}
