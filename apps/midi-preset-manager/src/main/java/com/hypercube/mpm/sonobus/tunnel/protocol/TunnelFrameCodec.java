package com.hypercube.mpm.sonobus.tunnel.protocol;

import org.springframework.stereotype.Component;

import java.nio.ByteBuffer;
import java.util.Arrays;

/**
 * Binary framing used for the SonoBus tunnel inside MPM WebSocket binary messages.
 * <pre>
 * +--------+---------+-------+--------+----------------+
 * | 'S' 'T'| version | type  | flowId | payload (n)    |
 * | 2 bytes| 1 byte  | 1 byte| 4 bytes| big endian     |
 * +--------+---------+-------+--------+----------------+
 * </pre>
 * MPM protocol messages start with the ordinal of {@code NetworkMessageType} (0..6), so the
 * {@code ST} magic unambiguously identifies a tunnel frame on the shared WebSocket.
 */
@Component
public class TunnelFrameCodec {
    public static final byte MAGIC_0 = 'S';
    public static final byte MAGIC_1 = 'T';
    public static final byte VERSION = 1;
    public static final int HEADER_LENGTH = 8;
    public static final int MAX_PAYLOAD_LENGTH = 1024 * 1024;

    /**
     * @return true when the binary payload looks like a SonicBus tunnel frame rather than an MPM message
     */
    public static boolean isTunnelFrame(byte[] data) {
        return data != null
                && data.length >= HEADER_LENGTH
                && data[0] == MAGIC_0
                && data[1] == MAGIC_1
                && data[2] == VERSION;
    }

    /**
     * Priority frames (peer audio/chat datagrams and AOO UDP control) can overtake MPM MIDI and
     * tunnel TCP chunks in the WebSocket send queue. Datagram-like tunnel frames do not require a
     * strict order relative to the TCP control stream.
     */
    public static boolean isHighPriorityFrame(byte[] data) {
        if (!isTunnelFrame(data)) {
            return false;
        }
        try {
            FrameType type = FrameType.fromCode(data[3] & 0xFF);
            return switch (type) {
                case PEER_BIND, PEER_DATA, PEER_UNBIND, UDP_CTRL -> true;
                default -> false;
            };
        } catch (RuntimeException e) {
            return false;
        }
    }

    public byte[] encode(TunnelFrame frame) {
        if (frame == null || frame.getType() == null) {
            throw new IllegalArgumentException("Frame and frame type are required");
        }
        byte[] payload = frame.getPayload() == null ? new byte[0] : frame.getPayload();
        if (payload.length > MAX_PAYLOAD_LENGTH) {
            throw new IllegalArgumentException("Tunnel frame payload too large: " + payload.length);
        }
        ByteBuffer buffer = ByteBuffer.allocate(HEADER_LENGTH + payload.length);
        buffer.put(MAGIC_0);
        buffer.put(MAGIC_1);
        buffer.put(VERSION);
        buffer.put((byte) frame.getType().getCode());
        buffer.putInt(frame.getFlowId());
        buffer.put(payload);
        return buffer.array();
    }

    public TunnelFrame decode(byte[] data) {
        if (data == null || data.length < HEADER_LENGTH) {
            throw new IllegalArgumentException("Tunnel frame too short: " + (data == null ? 0 : data.length));
        }
        ByteBuffer buffer = ByteBuffer.wrap(data);
        byte magic0 = buffer.get();
        byte magic1 = buffer.get();
        if (magic0 != MAGIC_0 || magic1 != MAGIC_1) {
            throw new IllegalArgumentException("Invalid tunnel frame magic");
        }
        byte version = buffer.get();
        if (version != VERSION) {
            throw new IllegalArgumentException("Unsupported tunnel frame version: " + version);
        }
        FrameType type = FrameType.fromCode(buffer.get() & 0xFF);
        int flowId = buffer.getInt();
        int payloadLength = buffer.remaining();
        if (payloadLength > MAX_PAYLOAD_LENGTH) {
            throw new IllegalArgumentException("Tunnel frame payload too large: " + payloadLength);
        }
        byte[] payload = payloadLength == 0 ? new byte[0] : Arrays.copyOfRange(data, HEADER_LENGTH, data.length);
        return new TunnelFrame(type, flowId, payload);
    }
}
