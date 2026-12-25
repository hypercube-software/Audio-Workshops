package com.hypercube.mpm.sonobus.tunnel.protocol;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

import java.nio.charset.StandardCharsets;

@Getter
@Setter
@AllArgsConstructor
public class TunnelFrame {
    public static final int FLOW_CONTROL = 0;
    private static final byte[] EMPTY = new byte[0];

    private FrameType type;
    private int flowId;
    private byte[] payload;

    public static TunnelFrame of(FrameType type, int flowId, byte[] payload) {
        return new TunnelFrame(type, flowId, payload == null ? EMPTY : payload);
    }

    public static TunnelFrame tcpData(byte[] data) {
        return of(FrameType.TCP_DATA, FLOW_CONTROL, data);
    }

    public static TunnelFrame tcpClose() {
        return of(FrameType.TCP_CLOSE, FLOW_CONTROL, EMPTY);
    }

    public static TunnelFrame udpControl(byte[] datagram) {
        return of(FrameType.UDP_CTRL, FLOW_CONTROL, datagram);
    }

    public static TunnelFrame peerBind(int peerPort, PeerBindInfo info) {
        return of(FrameType.PEER_BIND, peerPort, info.encode());
    }

    public static TunnelFrame peerData(int peerPort, byte[] datagram) {
        return of(FrameType.PEER_DATA, peerPort, datagram);
    }

    public static TunnelFrame peerUnbind(int peerPort) {
        return of(FrameType.PEER_UNBIND, peerPort, EMPTY);
    }

    public static TunnelFrame error(String message) {
        return of(FrameType.ERROR, FLOW_CONTROL, message.getBytes(StandardCharsets.UTF_8));
    }

    public static TunnelFrame hello(String sessionName, String password) {
        return of(FrameType.HELLO, FLOW_CONTROL, new TunnelHello(sessionName, password).encode());
    }

    public static TunnelFrame sessionClose() {
        return of(FrameType.SESSION_CLOSE, FLOW_CONTROL, EMPTY);
    }

    public static TunnelFrame sessionOpen() {
        return of(FrameType.SESSION_OPEN, FLOW_CONTROL, EMPTY);
    }

    public static TunnelFrame ping() {
        return of(FrameType.PING, FLOW_CONTROL, EMPTY);
    }

    public static TunnelFrame pong() {
        return of(FrameType.PONG, FLOW_CONTROL, EMPTY);
    }

    public static TunnelFrame hello(String sessionName, String password, String clientId) {
        return of(FrameType.HELLO, FLOW_CONTROL, new TunnelHello(sessionName, password, clientId).encode());
    }
}
