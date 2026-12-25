package com.hypercube.mpm.sonobus.tunnel.aoo;

/**
 * Bridge between the stream rewriter and the local tunnel session: allocates and releases local
 * UDP relay ports for SonoBus peers.
 */
public interface PeerBindingHandler {
    /**
     * Allocate a local UDP relay port for the announced peer and return it.
     */
    int bindPeer(String group, String user, String publicHost, int publicPort, String localHost, int localPort);

    /**
     * Release a local UDP relay port previously returned by {@link #bindPeer}.
     */
    void unbindPeer(int peerPort);
}
