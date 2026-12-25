package com.hypercube.mpm.sonobus.tunnel.protocol;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.Arrays;

/**
 * Frame types of the SonoBus tunnel multiplexed inside the MPM WebSocket.
 */
@Getter
@RequiredArgsConstructor
public enum FrameType {
    /** Bytes of the tunnelled TCP stream (flow 0). */
    TCP_DATA(1),
    /** End of stream in one direction of the tunnelled TCP connection (flow 0). */
    TCP_CLOSE(2),
    /** UDP datagram exchanged with the SonoBus connection server (flow 0). */
    UDP_CTRL(3),
    /** Announces a peer flow: payload is a {@link PeerBindInfo}. */
    PEER_BIND(4),
    /** UDP datagram exchanged with a SonoBus peer (flow = peer port). */
    PEER_DATA(5),
    /** Releases a peer flow. */
    PEER_UNBIND(6),
    /** Human readable error message sent by the tunnel server. */
    ERROR(7),
    /** Authentication handshake sent by the client before any other frame (flow 0). */
    HELLO(8),
    /**
     * The client closed or replaced its local SonoBus TCP connection: the server must close the
     * current tunnelled session (TCP and peer flows) while keeping the shared WebSocket open.
     */
    SESSION_CLOSE(9),
    /**
     * Opens a fresh tunnelled SonoBus session for a new local SonoBus TCP connection. The server
     * closes any previous session, opens a new one and echoes this frame as acknowledgement.
     */
    SESSION_OPEN(10),
    /** Tunnel keepalive sent by the client when no traffic has been observed. */
    PING(11),
    /** Tunnel keepalive reply sent by the server. */
    PONG(12);

    private final int code;

    public static FrameType fromCode(int code) {
        return Arrays.stream(values())
                .filter(type -> type.code == code)
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Unknown tunnel frame type: " + code));
    }
}
