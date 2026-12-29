package com.hypercube.workshop.midiworkshop.api.ports.remote.msg;

import com.hypercube.workshop.midiworkshop.api.errors.MidiConfigError;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;

@AllArgsConstructor
@Getter
public abstract class NetworkMessage {
    private NetWorkMessageOrigin origin;
    private NetworkMessageType type;
    private long networkId;

    public static NetworkMessage deserialize(NetWorkMessageOrigin origin, InputStream in) {
        try {
            int typeOrdinal = readInt8(in);
            NetworkMessageType[] types = NetworkMessageType.values();
            if (typeOrdinal < 0 || typeOrdinal >= types.length) {
                throw new IOException("Unknown network message type: " + typeOrdinal);
            }
            NetworkMessageType type = types[typeOrdinal];
            long networkId = type.isNetworkId() ? readInt32(in) : 0L;
            NetworkMessage msg = switch (type) {
                case OPEN_SESSION -> new OpenSesssionNetworkMessage(origin, networkId);
                case CLOSE_SESSION -> new CloseSessionNetworkMessage(origin, networkId);
                case MIDI_EVENT -> new MidiNetworkMessage(origin, networkId);
                case AUTHENTICATION_FAILED, SESSION_EXPIRED -> new SessionErrorNetworkMessage(origin, networkId, type);
                case QUERY_SESSION -> new QuerySessionNetworkMessage(origin);
                case SESSION_CONFIG -> new SessionConfigNetworkMessage(origin);
                case CLOCK_TEMPO -> new ClockTempoNetworkMessage(origin, networkId);
                case PING -> new PingNetworkMessage(origin, networkId);
                case PONG -> new PongNetworkMessage(origin, networkId);
                case PLAYOUT_DELAY -> new PlayoutDelayNetworkMessage(origin, networkId);
            };
            msg.completeDeserialize(in);
            return msg;
        } catch (IOException e) {
            throw new MidiConfigError(e);
        }
    }

    protected static int readInt8(InputStream in) throws IOException {
        int v = in.read();
        if (v == -1) {
            throw new IOException("Connection lost");
        }
        return v;
    }

    protected static long readInt32(InputStream in) throws IOException {
        int a = in.read();
        int b = in.read();
        int c = in.read();
        int d = in.read();
        if ((a | b | c | d) < 0) {
            throw new IOException("Connection lost");
        }
        return ((long) a << 24) | ((long) b << 16) | ((long) c << 8) | d;
    }

    protected static int readInt16(InputStream in) throws IOException {
        int a = in.read();
        int b = in.read();
        if ((a | b) < 0) {
            throw new IOException("Connection lost");
        }
        return (a << 8) | b;
    }

    protected static String readString(InputStream in) throws IOException {
        int size = readInt16(in);
        if (size == 0) {
            return "";
        }
        byte[] bytes = in.readNBytes(size);
        if (bytes.length != size) {
            throw new IOException("Connection lost");
        }
        return new String(bytes, StandardCharsets.UTF_8);
    }

    public String getHexNetworkId() {
        return "%08X".formatted(networkId);
    }

    public byte[] serialize() {
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            serialize(out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new MidiConfigError(e);
        }
    }

    public abstract void serialize(OutputStream out);

    public static NetworkMessage deserialize(NetWorkMessageOrigin origin, byte[] payload) {
        return deserialize(origin, new ByteArrayInputStream(payload));
    }

    protected void completeDeserialize(InputStream in) throws IOException {
        // does nothing by default
    }

    protected void writeInt8(OutputStream out, int value) throws IOException {
        out.write(value & 0xFF);
    }

    protected void writeInt32(OutputStream out, long value) throws IOException {
        long a = (value >> 24) & 0xFF;
        long b = (value >> 16) & 0xFF;
        long c = (value >> 8) & 0xFF;
        long d = (value >> 0) & 0xFF;
        out.write((byte) a);
        out.write((byte) b);
        out.write((byte) c);
        out.write((byte) d);
    }

    protected void writeInt16(OutputStream out, long value) throws IOException {
        long a = (value >> 8) & 0xFF;
        long b = (value >> 0) & 0xFF;
        out.write((byte) a);
        out.write((byte) b);
    }

    protected void writeString(OutputStream out, String value) throws IOException {
        byte[] payload = value == null ? new byte[0] : value.getBytes(StandardCharsets.UTF_8);
        writeInt16(out, payload.length);
        out.write(payload);
    }

    protected void serializeHeader(OutputStream out) throws IOException {
        out.write(type.ordinal());
        if (type.isNetworkId()) {
            writeInt32(out, networkId);
        }
    }

}
