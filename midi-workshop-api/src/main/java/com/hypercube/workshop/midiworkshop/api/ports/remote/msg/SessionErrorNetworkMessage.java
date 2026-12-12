package com.hypercube.workshop.midiworkshop.api.ports.remote.msg;

import com.hypercube.workshop.midiworkshop.api.errors.MidiError;
import lombok.Getter;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;

/**
 * TCP only response sent by the server when a session is rejected or expired.
 * <p>UDP is send and forget, so this message is never sent over UDP.</p>
 */
@Getter
public class SessionErrorNetworkMessage extends NetworkMessage {
    /**
     * Human readable reason, safe to log.
     */
    private String reason;

    public SessionErrorNetworkMessage(NetWorkMessageOrigin origin, long networkId, NetworkMessageType type, String reason) {
        super(origin, type, networkId);
        if (type != NetworkMessageType.AUTHENTICATION_FAILED && type != NetworkMessageType.SESSION_EXPIRED) {
            throw new IllegalArgumentException("Unexpected session error type: " + type);
        }
        this.reason = reason;
    }

    SessionErrorNetworkMessage(NetWorkMessageOrigin origin, long networkId, NetworkMessageType type) {
        this(origin, networkId, type, null);
    }

    @Override
    public void serialize(OutputStream out) {
        try {
            serializeHeader(out);
            byte[] payload = reason == null ? new byte[0] : reason.getBytes(StandardCharsets.UTF_8);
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
        reason = size == 0 ? null : new String(in.readNBytes(size), StandardCharsets.UTF_8);
    }
}
