package com.hypercube.mpm.sonobus.tunnel.aoo;

import com.hypercube.mpm.sonobus.tunnel.protocol.OscAooCodec;
import com.hypercube.mpm.sonobus.tunnel.protocol.PeerJoinMessage;
import com.hypercube.mpm.sonobus.tunnel.protocol.PeerLeaveMessage;
import com.hypercube.mpm.sonobus.tunnel.protocol.SlipCodec;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AooPeerJoinRewriterTest {
    private static final String GROUP = "phonic-garden-session";
    private static final String USER = "MPM client";
    private static final String REWRITE_HOST = "127.0.0.1";
    private static final int LOCAL_FLOW_PORT = 13001;

    @Mock
    private PeerBindingHandler bindingHandler;

    private final OscAooCodec oscCodec = new OscAooCodec();
    private AooPeerJoinRewriter rewriter;

    @BeforeEach
    void setUp() {
        rewriter = new AooPeerJoinRewriter(REWRITE_HOST, oscCodec, bindingHandler);
    }

    @Test
    void rewritesPeerJoinEvenWhenSplitAcrossChunks() {
        PeerJoinMessage original = new PeerJoinMessage(GROUP, USER, "192.168.1.50", 5555, "10.0.0.2", 5555, 99L);
        when(bindingHandler.bindPeer(GROUP, USER, "192.168.1.50", 5555, "10.0.0.2", 5555))
                .thenReturn(LOCAL_FLOW_PORT);

        byte[] input = SlipCodec.encode(oscCodec.encodePeerJoin(original));
        byte[] output = rewriteInChunks(input, new int[]{1, 2, 5, 7, 11, 13, 3, 4, 17, 1000});

        byte[] expectedPacket = oscCodec.encodePeerJoin(
                new PeerJoinMessage(GROUP, USER, REWRITE_HOST, LOCAL_FLOW_PORT, REWRITE_HOST, LOCAL_FLOW_PORT, 99L));
        byte[] expected = concat(new byte[]{(byte) SlipCodec.END}, SlipCodec.encode(expectedPacket));

        assertThat(output).isEqualTo(expected);
        verify(bindingHandler, times(1)).bindPeer(GROUP, USER, "192.168.1.50", 5555, "10.0.0.2", 5555);
        verifyNoMoreInteractions(bindingHandler);
    }

    @Test
    void keepsSamePortForSamePeerAndRebindsAfterLeave() {
        PeerJoinMessage join = new PeerJoinMessage(GROUP, "bob", "192.168.1.50", 5555, "10.0.0.2", 5555, 1L);
        PeerLeaveMessage leave = new PeerLeaveMessage(GROUP, "bob");
        when(bindingHandler.bindPeer(GROUP, "bob", "192.168.1.50", 5555, "10.0.0.2", 5555))
                .thenReturn(LOCAL_FLOW_PORT, LOCAL_FLOW_PORT + 1);

        byte[] joinBytes = SlipCodec.encode(oscCodec.encodePeerJoin(join));
        byte[] leaveBytes = SlipCodec.encode(oscCodec.encodePeerLeave(leave));

        assertThat(rewriter.rewrite(joinBytes)).isEqualTo(rewrittenJoin(join, LOCAL_FLOW_PORT));
        assertThat(rewriter.rewrite(joinBytes)).isEqualTo(rewrittenJoin(join, LOCAL_FLOW_PORT));
        verify(bindingHandler, times(1)).bindPeer(GROUP, "bob", "192.168.1.50", 5555, "10.0.0.2", 5555);

        assertThat(rewriter.rewrite(leaveBytes)).isEqualTo(leaveBytes);
        verify(bindingHandler).unbindPeer(LOCAL_FLOW_PORT);

        assertThat(rewriter.rewrite(joinBytes)).isEqualTo(rewrittenJoin(join, LOCAL_FLOW_PORT + 1));
        verify(bindingHandler, times(2)).bindPeer(GROUP, "bob", "192.168.1.50", 5555, "10.0.0.2", 5555);
        verifyNoMoreInteractions(bindingHandler);
    }

    @Test
    void passesThroughOtherDataUnchangedAndFlushesIncompletePacket() {
        byte[] unrelatedOsc = "/aoo/client/login\0\0\0\0,i\0\0".getBytes(StandardCharsets.US_ASCII);
        byte[] input = concat(
                new byte[]{(byte) SlipCodec.END, (byte) SlipCodec.END},
                SlipCodec.encode(unrelatedOsc),
                new byte[]{(byte) SlipCodec.END, 0x00, 0x01, 0x02, (byte) 0xFF});
        assertThat(rewriteInChunks(input, new int[]{3, 1, 9, 4, 2})).isEqualTo(input);
        verifyNoMoreInteractions(bindingHandler);

        PeerJoinMessage original = new PeerJoinMessage(GROUP, USER, "192.168.1.50", 5555, "10.0.0.2", 5555, 99L);
        byte[] joinInput = SlipCodec.encode(oscCodec.encodePeerJoin(original));
        byte[] firstHalf = Arrays.copyOf(joinInput, joinInput.length / 2);
        byte[] secondHalf = Arrays.copyOfRange(joinInput, joinInput.length / 2, joinInput.length);
        byte[] part1 = rewriter.rewrite(firstHalf);
        byte[] flushed = rewriter.flush();
        assertThat(concat(part1, flushed, rewriter.rewrite(secondHalf))).isEqualTo(joinInput);
    }

    @Test
    void forwardsOriginalPeerJoinWhenBindingFails() {
        PeerJoinMessage original = new PeerJoinMessage(GROUP, USER, "192.168.1.50", 5555, "10.0.0.2", 5555, 99L);
        when(bindingHandler.bindPeer(GROUP, USER, "192.168.1.50", 5555, "10.0.0.2", 5555))
                .thenThrow(new IllegalStateException("no free port"));

        byte[] input = SlipCodec.encode(oscCodec.encodePeerJoin(original));
        assertThat(rewriter.rewrite(input)).isEqualTo(input);
    }

    private byte[] rewrittenJoin(PeerJoinMessage original, int port) {
        byte[] packet = oscCodec.encodePeerJoin(new PeerJoinMessage(original.getGroup(), original.getUser(),
                REWRITE_HOST, port, REWRITE_HOST, port, original.getToken()));
        return concat(new byte[]{(byte) SlipCodec.END}, SlipCodec.encode(packet));
    }

    private byte[] rewriteInChunks(byte[] input, int[] chunkSizes) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        int offset = 0;
        int index = 0;
        while (offset < input.length) {
            int size = Math.min(chunkSizes[index % chunkSizes.length], input.length - offset);
            out.writeBytes(rewriter.rewrite(Arrays.copyOfRange(input, offset, offset + size)));
            offset += size;
            index++;
        }
        out.writeBytes(rewriter.flush());
        return out.toByteArray();
    }

    private static byte[] concat(byte[]... arrays) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        for (byte[] array : arrays) {
            out.writeBytes(array);
        }
        return out.toByteArray();
    }
}
