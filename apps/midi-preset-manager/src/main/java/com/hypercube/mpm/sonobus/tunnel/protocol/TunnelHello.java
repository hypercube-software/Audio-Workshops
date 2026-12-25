package com.hypercube.mpm.sonobus.tunnel.protocol;

import lombok.Getter;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;

/**
 * Credentials sent in the first tunnel frame of a WebSocket connection so the MPM server only
 * enables the SonoBus relay for a client that knows the active session name and password. The
 * optional client id identifies one MPM installation so a reconnection can evict the previous
 * tunnel session of the same client immediately.
 */
@Getter
public class TunnelHello {
    private final String sessionName;
    private final String password;
    private final String clientId;

    public TunnelHello(String sessionName, String password) {
        this(sessionName, password, "");
    }

    public TunnelHello(String sessionName, String password, String clientId) {
        this.sessionName = sessionName == null ? "" : sessionName;
        this.password = password == null ? "" : password;
        this.clientId = clientId == null ? "" : clientId;
    }

    public byte[] encode() {
        try {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream(96);
            DataOutputStream out = new DataOutputStream(bytes);
            out.writeUTF(sessionName);
            out.writeUTF(password);
            out.writeUTF(clientId);
            out.flush();
            return bytes.toByteArray();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    public static TunnelHello decode(byte[] payload) {
        try {
            DataInputStream in = new DataInputStream(new ByteArrayInputStream(payload));
            String sessionName = in.readUTF();
            String password = in.readUTF();
            String clientId = "";
            if (in.available() > 0) {
                try {
                    clientId = in.readUTF();
                } catch (IOException ignored) {
                    // older client without client id
                }
            }
            return new TunnelHello(sessionName, password, clientId);
        } catch (IOException | IllegalArgumentException e) {
            throw new IllegalArgumentException("Invalid HELLO payload", e);
        }
    }
}
