package com.hypercube.mpm.sonobus.tunnel.core;

import com.hypercube.mpm.sonobus.tunnel.protocol.TunnelFrame;

/**
 * Sends tunnel frames on an already multiplexed WebSocket channel. Implementing classes must never
 * close the shared WebSocket when the tunnel session ends.
 */
public interface TunnelSender {
    boolean isOpen();

    boolean send(TunnelFrame frame);

    default boolean awaitOpen(long timeoutMs) throws InterruptedException {
        return isOpen();
    }
}
