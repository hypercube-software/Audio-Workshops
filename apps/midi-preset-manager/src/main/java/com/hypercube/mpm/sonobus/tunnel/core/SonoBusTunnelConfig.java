package com.hypercube.mpm.sonobus.tunnel.core;

/**
 * Configuration of one side of the embedded SonoBus tunnel (values from the SonoBusTunnel
 * experiment, with MPM defaults).
 */
public record SonoBusTunnelConfig(
        String localHost,
        int localPort,
        int peerPort,
        int maxPeerPorts,
        String advertiseHost,
        boolean aooRewrite,
        String targetHost,
        int targetPort,
        int remoteUdpPort,
        int connectTimeoutMs) {
    public static SonoBusTunnelConfig forClient(int localPort, int peerPort, int maxPeerPorts, String advertiseHost) {
        return new SonoBusTunnelConfig("127.0.0.1", localPort, peerPort, maxPeerPorts,
                advertiseHost == null || advertiseHost.isBlank() ? "127.0.0.1" : advertiseHost.trim(),
                true, "127.0.0.1", 10999, 0, 5000);
    }

    public static SonoBusTunnelConfig forServer(String targetHost, int targetPort) {
        return new SonoBusTunnelConfig("127.0.0.1", 0, 0, 0, "127.0.0.1", false,
                targetHost == null || targetHost.isBlank() ? "127.0.0.1" : targetHost.trim(),
                targetPort <= 0 ? 10999 : targetPort, 0, 5000);
    }
}
