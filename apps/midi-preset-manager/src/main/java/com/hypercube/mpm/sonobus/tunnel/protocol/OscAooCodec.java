package com.hypercube.mpm.sonobus.tunnel.protocol;

import org.springframework.stereotype.Component;

import java.io.ByteArrayOutputStream;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.Optional;

/**
 * Minimal OSC reader/writer for the few AOO server-to-client control messages the tunnel
 * needs to understand. Anything that does not decode exactly is reported as empty so the
 * caller can forward the original bytes untouched.
 */
@Component
public class OscAooCodec {
    public static final String PATTERN_PEER_JOIN = "/aoo/client/peer/join";
    public static final String PATTERN_PEER_LEAVE = "/aoo/client/peer/leave";

    private static final String JOIN_TAGS_WITH_TOKEN = ",sssisih";
    private static final String JOIN_TAGS_WITHOUT_TOKEN = ",sssisi";
    private static final String LEAVE_TAGS = ",ss";

    public Optional<PeerJoinMessage> parsePeerJoin(byte[] packet) {
        try {
            Cursor cursor = new Cursor(packet);
            if (!PATTERN_PEER_JOIN.equals(cursor.readString())) {
                return Optional.empty();
            }
            String tags = cursor.readString();
            boolean withToken;
            if (JOIN_TAGS_WITH_TOKEN.equals(tags)) {
                withToken = true;
            } else if (JOIN_TAGS_WITHOUT_TOKEN.equals(tags)) {
                withToken = false;
            } else {
                return Optional.empty();
            }
            String group = cursor.readString();
            String user = cursor.readString();
            String publicHost = cursor.readString();
            int publicPort = cursor.readInt32();
            String localHost = cursor.readString();
            int localPort = cursor.readInt32();
            Long token = withToken ? cursor.readInt64() : null;
            return Optional.of(new PeerJoinMessage(group, user, publicHost, publicPort, localHost, localPort, token));
        } catch (RuntimeException e) {
            return Optional.empty();
        }
    }

    public byte[] encodePeerJoin(PeerJoinMessage message) {
        ByteArrayOutputStream out = new ByteArrayOutputStream(160);
        writeString(out, PATTERN_PEER_JOIN);
        boolean withToken = message.getToken() != null;
        writeString(out, withToken ? JOIN_TAGS_WITH_TOKEN : JOIN_TAGS_WITHOUT_TOKEN);
        writeString(out, message.getGroup());
        writeString(out, message.getUser());
        writeString(out, message.getPublicHost());
        writeInt32(out, message.getPublicPort());
        writeString(out, message.getLocalHost());
        writeInt32(out, message.getLocalPort());
        if (withToken) {
            writeInt64(out, message.getToken());
        }
        return out.toByteArray();
    }

    public Optional<PeerLeaveMessage> parsePeerLeave(byte[] packet) {
        try {
            Cursor cursor = new Cursor(packet);
            if (!PATTERN_PEER_LEAVE.equals(cursor.readString())) {
                return Optional.empty();
            }
            if (!LEAVE_TAGS.equals(cursor.readString())) {
                return Optional.empty();
            }
            return Optional.of(new PeerLeaveMessage(cursor.readString(), cursor.readString()));
        } catch (RuntimeException e) {
            return Optional.empty();
        }
    }

    public byte[] encodePeerLeave(PeerLeaveMessage message) {
        ByteArrayOutputStream out = new ByteArrayOutputStream(64);
        writeString(out, PATTERN_PEER_LEAVE);
        writeString(out, LEAVE_TAGS);
        writeString(out, message.getGroup());
        writeString(out, message.getUser());
        return out.toByteArray();
    }

    private static void writeString(ByteArrayOutputStream out, String value) {
        if (value == null) {
            throw new IllegalArgumentException("OSC string must not be null");
        }
        byte[] bytes = value.getBytes(StandardCharsets.UTF_8);
        out.write(bytes, 0, bytes.length);
        out.write(0);
        int padding = (4 - (out.size() % 4)) % 4;
        for (int i = 0; i < padding; i++) {
            out.write(0);
        }
    }

    private static void writeInt32(ByteArrayOutputStream out, int value) {
        out.write((value >>> 24) & 0xFF);
        out.write((value >>> 16) & 0xFF);
        out.write((value >>> 8) & 0xFF);
        out.write(value & 0xFF);
    }

    private static void writeInt64(ByteArrayOutputStream out, long value) {
        for (int shift = 56; shift >= 0; shift -= 8) {
            out.write((int) ((value >>> shift) & 0xFF));
        }
    }

    private static final class Cursor {
        private final ByteBuffer buffer;

        private Cursor(byte[] packet) {
            if (packet == null) {
                throw new IllegalArgumentException("OSC packet must not be null");
            }
            this.buffer = ByteBuffer.wrap(packet);
        }

        private String readString() {
            int start = buffer.position();
            int end = start;
            while (end < buffer.limit() && buffer.get(end) != 0) {
                end++;
            }
            if (end >= buffer.limit()) {
                throw new IllegalArgumentException("Unterminated OSC string");
            }
            byte[] bytes = new byte[end - start];
            buffer.get(bytes);
            buffer.get(); // NUL terminator
            int next = (buffer.position() + 3) & ~3;
            if (next > buffer.limit()) {
                throw new IllegalArgumentException("Truncated OSC padding");
            }
            buffer.position(next);
            return new String(bytes, StandardCharsets.UTF_8);
        }

        private int readInt32() {
            require(4);
            return buffer.getInt();
        }

        private long readInt64() {
            require(8);
            return buffer.getLong();
        }

        private void require(int count) {
            if (buffer.remaining() < count) {
                throw new IllegalArgumentException("Truncated OSC argument");
            }
        }
    }
}
