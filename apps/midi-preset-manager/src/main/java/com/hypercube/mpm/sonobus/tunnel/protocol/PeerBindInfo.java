package com.hypercube.mpm.sonobus.tunnel.protocol;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;

/**
 * Original (real) addresses of a SonoBus peer, as advertised by the AOO server. Sent by the
 * local side of the tunnel to the remote side so it knows where to relay peer datagrams.
 */
@Getter
@Setter
@AllArgsConstructor
public class PeerBindInfo {
    private String publicHost;
    private int publicPort;
    private String localHost;
    private int localPort;

    public byte[] encode() {
        try {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream(64);
            DataOutputStream out = new DataOutputStream(bytes);
            out.writeUTF(publicHost);
            out.writeShort(publicPort);
            out.writeUTF(localHost);
            out.writeShort(localPort);
            out.flush();
            return bytes.toByteArray();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    public static PeerBindInfo decode(byte[] payload) {
        try {
            DataInputStream in = new DataInputStream(new ByteArrayInputStream(payload));
            String publicHost = in.readUTF();
            int publicPort = in.readUnsignedShort();
            String localHost = in.readUTF();
            int localPort = in.readUnsignedShort();
            return new PeerBindInfo(publicHost, publicPort, localHost, localPort);
        } catch (IOException | IllegalArgumentException e) {
            throw new IllegalArgumentException("Invalid PEER_BIND payload", e);
        }
    }
}
