package com.hypercube.mpm.sonobus.tunnel.protocol;

import java.io.ByteArrayOutputStream;

/**
 * SLIP framing as used by AOO on its TCP control channel (RFC 1055 style with modern escape bytes).
 */
public final class SlipCodec {
    public static final int END = 0xC0;
    public static final int ESC = 0xDB;
    public static final int ESC_END = 0xDC;
    public static final int ESC_ESC = 0xDD;

    private SlipCodec() {
    }

    public static byte[] encode(byte[] packet) {
        ByteArrayOutputStream out = new ByteArrayOutputStream(packet.length + 4);
        out.write(END);
        for (byte value : packet) {
            int b = value & 0xFF;
            if (b == END) {
                out.write(ESC);
                out.write(ESC_END);
            } else if (b == ESC) {
                out.write(ESC);
                out.write(ESC_ESC);
            } else {
                out.write(b);
            }
        }
        out.write(END);
        return out.toByteArray();
    }

    /**
     * Decodes the content of one SLIP packet (delimiters excluded). Returns {@code null} for
     * empty or malformed packets.
     */
    public static byte[] decode(byte[] raw) {
        if (raw == null || raw.length == 0) {
            return null;
        }
        ByteArrayOutputStream out = new ByteArrayOutputStream(raw.length);
        for (int i = 0; i < raw.length; i++) {
            int b = raw[i] & 0xFF;
            if (b == END) {
                continue;
            }
            if (b == ESC) {
                if (++i >= raw.length) {
                    return null;
                }
                int next = raw[i] & 0xFF;
                if (next == ESC_END) {
                    out.write(END);
                } else if (next == ESC_ESC) {
                    out.write(ESC);
                } else if (next == END) {
                    return null;
                } else {
                    out.write(next);
                }
            } else {
                out.write(b);
            }
        }
        return out.size() == 0 ? null : out.toByteArray();
    }
}
