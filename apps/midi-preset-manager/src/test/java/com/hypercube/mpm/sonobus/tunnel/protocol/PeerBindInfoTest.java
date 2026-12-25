package com.hypercube.mpm.sonobus.tunnel.protocol;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PeerBindInfoTest {
    @Test
    void roundTripsAddresses() {
        PeerBindInfo info = new PeerBindInfo("203.0.113.10", 51000, "192.168.1.20", 52000);
        assertThat(PeerBindInfo.decode(info.encode())).usingRecursiveComparison().isEqualTo(info);
    }

    @Test
    void rejectsTruncatedPayload() {
        byte[] encoded = new PeerBindInfo("127.0.0.1", 12000, "127.0.0.1", 12000).encode();
        assertThatThrownBy(() -> PeerBindInfo.decode(java.util.Arrays.copyOf(encoded, encoded.length - 3)))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
