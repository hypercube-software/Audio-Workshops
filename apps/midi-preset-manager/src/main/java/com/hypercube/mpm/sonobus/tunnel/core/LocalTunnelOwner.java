package com.hypercube.mpm.sonobus.tunnel.core;

import java.net.InetSocketAddress;

/**
 * Callbacks from a local tunnel session to the local tunnel endpoint owning the UDP server socket.
 */
public interface LocalTunnelOwner {
    void sendServerUdpReply(InetSocketAddress target, byte[] payload);

    void onSessionClosed(LocalTunnelSession session);
}
