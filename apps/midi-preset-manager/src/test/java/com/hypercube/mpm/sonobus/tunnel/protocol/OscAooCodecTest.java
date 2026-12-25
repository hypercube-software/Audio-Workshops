package com.hypercube.mpm.sonobus.tunnel.protocol;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;

class OscAooCodecTest {
    private final OscAooCodec codec = new OscAooCodec();

    @Test
    void roundTripsPeerJoinWithAndWithoutToken() {
        PeerJoinMessage withToken = new PeerJoinMessage("group", "alice", "203.0.113.1", 6000,
                "192.168.1.2", 6001, 1234567890123L);
        PeerJoinMessage decodedWithToken = codec.parsePeerJoin(codec.encodePeerJoin(withToken)).orElseThrow();
        assertThat(decodedWithToken).isEqualTo(withToken);

        PeerJoinMessage withoutToken = new PeerJoinMessage("group", "bob", "203.0.113.2", 7000,
                "10.0.0.3", 7001, null);
        PeerJoinMessage decodedWithoutToken = codec.parsePeerJoin(codec.encodePeerJoin(withoutToken)).orElseThrow();
        assertThat(decodedWithoutToken).isEqualTo(withoutToken);
    }

    @Test
    void encodesExactOscLayout() {
        byte[] encoded = codec.encodePeerJoin(new PeerJoinMessage("g", "u", "h", 1, "l", 2, null));
        String text = new String(encoded, StandardCharsets.ISO_8859_1);
        assertThat(text).isEqualTo("/aoo/client/peer/join\0\0\0,sssisi\0"
                + "g\0\0\0u\0\0\0h\0\0\0\0\0\0\1l\0\0\0\0\0\0\2");
        assertThat(encoded.length % 4).isZero();
    }

    @Test
    void roundTripsPeerLeave() {
        PeerLeaveMessage leave = new PeerLeaveMessage("group", "alice");
        assertThat(codec.parsePeerLeave(codec.encodePeerLeave(leave))).contains(leave);
    }

    @Test
    void rejectsOtherOscMessagesAndTruncatedPayloads() {
        byte[] login = "/aoo/client/login\0\0\0\0,i\0\0".getBytes(StandardCharsets.US_ASCII);
        assertThat(codec.parsePeerJoin(login)).isEmpty();
        assertThat(codec.parsePeerLeave(login)).isEmpty();

        byte[] join = codec.encodePeerJoin(new PeerJoinMessage("group", "alice", "h", 1, "l", 2, 3L));
        assertThat(codec.parsePeerJoin(java.util.Arrays.copyOf(join, join.length - 5))).isEmpty();
        assertThat(codec.parsePeerJoin(null)).isEmpty();
    }
}
