package com.hypercube.mpm.sonobus.tunnel.protocol;

import org.junit.jupiter.api.Test;

import java.util.Arrays;

import static org.assertj.core.api.Assertions.assertThat;

class SlipCodecTest {
    @Test
    void escapesEndAndEscBytes() {
        byte[] payload = new byte[]{1, (byte) SlipCodec.END, 2, (byte) SlipCodec.ESC, 3};
        byte[] encoded = SlipCodec.encode(payload);

        assertThat(encoded[0]).isEqualTo((byte) SlipCodec.END);
        assertThat(encoded[encoded.length - 1]).isEqualTo((byte) SlipCodec.END);
        assertThat(SlipCodec.decode(encoded)).isEqualTo(payload);
    }

    @Test
    void roundTripsArbitraryBytes() {
        byte[] payload = new byte[256];
        for (int i = 0; i < payload.length; i++) {
            payload[i] = (byte) i;
        }
        assertThat(SlipCodec.decode(SlipCodec.encode(payload))).isEqualTo(payload);
    }

    @Test
    void rejectsEmptyAndMalformedPackets() {
        assertThat(SlipCodec.decode(null)).isNull();
        assertThat(SlipCodec.decode(new byte[0])).isNull();
        assertThat(SlipCodec.decode(new byte[]{(byte) SlipCodec.END, (byte) SlipCodec.END})).isNull();
        assertThat(SlipCodec.decode(new byte[]{(byte) SlipCodec.ESC})).isNull();
        assertThat(SlipCodec.decode(new byte[]{(byte) SlipCodec.ESC, (byte) SlipCodec.END})).isNull();
    }

    @Test
    void ignoresLeadingDelimiters() {
        byte[] encoded = SlipCodec.encode("abc".getBytes());
        byte[] withExtraEnd = new byte[encoded.length + 1];
        withExtraEnd[0] = (byte) SlipCodec.END;
        System.arraycopy(encoded, 0, withExtraEnd, 1, encoded.length);
        assertThat(SlipCodec.decode(withExtraEnd)).isEqualTo("abc".getBytes());
    }

    @Test
    void decodeKeepsEscapedBytes() {
        byte[] raw = new byte[]{'A', (byte) SlipCodec.ESC, (byte) SlipCodec.ESC_END, 'B'};
        assertThat(Arrays.equals(SlipCodec.decode(raw), new byte[]{'A', (byte) SlipCodec.END, 'B'})).isTrue();
    }
}
