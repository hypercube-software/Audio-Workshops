package com.hypercube.mpm.sonobus.tunnel.protocol;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TunnelFrameCodecTest {
    private final TunnelFrameCodec codec = new TunnelFrameCodec();

    @Test
    void roundTripsEveryFrameType() {
        for (FrameType type : FrameType.values()) {
            byte[] payload = (type.name() + "-payload").getBytes(StandardCharsets.UTF_8);
            TunnelFrame original = TunnelFrame.of(type, 4242, payload);

            TunnelFrame decoded = codec.decode(codec.encode(original));

            assertThat(decoded.getType()).isEqualTo(type);
            assertThat(decoded.getFlowId()).isEqualTo(4242);
            assertThat(decoded.getPayload()).isEqualTo(payload);
        }
    }

    @Test
    void encodesHeaderInBigEndian() {
        byte[] encoded = codec.encode(TunnelFrame.of(FrameType.PEER_DATA, 0x01020304, new byte[]{7}));

        assertThat(encoded).hasSize(TunnelFrameCodec.HEADER_LENGTH + 1);
        assertThat(encoded[0]).isEqualTo((byte) 'S');
        assertThat(encoded[1]).isEqualTo((byte) 'T');
        assertThat(encoded[2]).isEqualTo(TunnelFrameCodec.VERSION);
        assertThat(encoded[3]).isEqualTo((byte) FrameType.PEER_DATA.getCode());
        assertThat(encoded[4]).isEqualTo((byte) 0x01);
        assertThat(encoded[5]).isEqualTo((byte) 0x02);
        assertThat(encoded[6]).isEqualTo((byte) 0x03);
        assertThat(encoded[7]).isEqualTo((byte) 0x04);
        assertThat(encoded[8]).isEqualTo((byte) 7);
    }

    @Test
    void handlesEmptyPayloadAndErrorText() {
        TunnelFrame decoded = codec.decode(codec.encode(TunnelFrame.tcpClose()));
        assertThat(decoded.getType()).isEqualTo(FrameType.TCP_CLOSE);
        assertThat(decoded.getFlowId()).isZero();
        assertThat(decoded.getPayload()).isEmpty();

        TunnelFrame error = codec.decode(codec.encode(TunnelFrame.error("boom")));
        assertThat(error.getType()).isEqualTo(FrameType.ERROR);
        assertThat(new String(error.getPayload(), StandardCharsets.UTF_8)).isEqualTo("boom");
    }

    @Test
    void roundTripsHelloCredentials() {
        TunnelFrame hello = TunnelFrame.hello("phonic-garden", "secret");
        TunnelFrame decoded = codec.decode(codec.encode(hello));
        TunnelHello credentials = TunnelHello.decode(decoded.getPayload());
        assertThat(credentials.getSessionName()).isEqualTo("phonic-garden");
        assertThat(credentials.getPassword()).isEqualTo("secret");
    }

    @Test
    void identifiesTunnelFramesWithoutConfusingMpmMessages() {
        byte[] tunnel = codec.encode(TunnelFrame.tcpData(new byte[]{1}));
        assertThat(TunnelFrameCodec.isTunnelFrame(tunnel)).isTrue();

        // MPM messages start with a NetworkMessageType ordinal (0..6).
        for (int ordinal = 0; ordinal <= 6; ordinal++) {
            assertThat(TunnelFrameCodec.isTunnelFrame(new byte[]{(byte) ordinal, 0, 0, 0, 0, 0, 0, 0})).isFalse();
        }
        assertThat(TunnelFrameCodec.isTunnelFrame(new byte[]{'S', 'T', 1})).isFalse();
        assertThat(TunnelFrameCodec.isTunnelFrame(null)).isFalse();
    }

    @Test
    void rejectsInvalidMagicVersionTypeAndTruncatedFrames() {
        byte[] encoded = codec.encode(TunnelFrame.tcpData(new byte[]{1}));
        byte[] badMagic = encoded.clone();
        badMagic[0] = 'X';
        assertThatThrownBy(() -> codec.decode(badMagic))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("magic");

        byte[] badVersion = encoded.clone();
        badVersion[2] = 99;
        assertThatThrownBy(() -> codec.decode(badVersion))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("version");

        byte[] badType = encoded.clone();
        badType[3] = 99;
        assertThatThrownBy(() -> codec.decode(badType))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("frame type");

        assertThatThrownBy(() -> codec.decode(new byte[]{'S', 'T', 1}))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("too short");
    }

    @Test
    void rejectsOversizedPayloadOnEncode() {
        byte[] huge = new byte[TunnelFrameCodec.MAX_PAYLOAD_LENGTH + 1];
        assertThatThrownBy(() -> codec.encode(TunnelFrame.tcpData(huge)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("too large");
    }
}
