package com.hypercube.mpm.sonobus.tunnel.core;

import lombok.Getter;

import java.net.InetSocketAddress;

/**
 * Server-side (remote) state of one SonoBus peer flow. All peer datagrams are sent and
 * received through the session control UDP socket, whose address is exactly the public
 * address the AOO server advertises to the other SonoBus for us.
 */
@Getter
public class RemotePeerFlow {
    private final int flowId;
    private final InetSocketAddress publicAddress;
    private final InetSocketAddress localAddress;
    private volatile InetSocketAddress realAddress;

    public RemotePeerFlow(int flowId, InetSocketAddress publicAddress, InetSocketAddress localAddress) {
        this.flowId = flowId;
        this.publicAddress = publicAddress;
        this.localAddress = localAddress;
    }

    public boolean matchesSource(InetSocketAddress source) {
        InetSocketAddress real = realAddress;
        if (real != null) {
            return real.equals(source);
        }
        return publicAddress.equals(source) || localAddress.equals(source);
    }

    public void learnRealAddress(InetSocketAddress source) {
        if (realAddress == null) {
            realAddress = source;
        }
    }
}
