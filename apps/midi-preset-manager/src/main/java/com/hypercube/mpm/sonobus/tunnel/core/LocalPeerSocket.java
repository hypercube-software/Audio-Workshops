package com.hypercube.mpm.sonobus.tunnel.core;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.Setter;

import java.net.DatagramSocket;
import java.net.InetSocketAddress;

/**
 * Local UDP socket facing SonoBus for one tunnelled peer flow.
 */
@Getter
@RequiredArgsConstructor
public class LocalPeerSocket {
    private final int flowId;
    private final DatagramSocket socket;

    /** UDP source address of the local SonoBus client, learned when it sends to this peer port. */
    @Setter
    private volatile InetSocketAddress clientAddress;
}
