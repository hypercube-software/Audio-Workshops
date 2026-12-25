package com.hypercube.mpm.sonobus.tunnel.testsupport;

import java.io.IOException;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.ServerSocket;

/**
 * Finds local ports that can be bound for both TCP and UDP on loopback, like the SonoBus tunnel
 * needs for its local connection server and peer relay ports.
 */
public final class TunnelTestPorts {
    private TunnelTestPorts() {
    }

    public static int freeTcpUdpPort() {
        InetAddress loopback = InetAddress.getLoopbackAddress();
        for (int attempt = 0; attempt < 200; attempt++) {
            try (ServerSocket tcp = new ServerSocket(0, 1, loopback)) {
                int port = tcp.getLocalPort();
                try (DatagramSocket udp = new DatagramSocket(null)) {
                    udp.bind(new InetSocketAddress(loopback, port));
                    return port;
                }
            } catch (IOException ignored) {
                // try another port
            }
        }
        throw new IllegalStateException("No free TCP+UDP port found on loopback");
    }

    public static int freeTcpUdpPortRange(int count) {
        InetAddress loopback = InetAddress.getLoopbackAddress();
        for (int base = 20000; base < 60000; base++) {
            if (!rangeAvailable(loopback, base, count)) {
                continue;
            }
            return base;
        }
        throw new IllegalStateException("No free TCP+UDP port range found on loopback");
    }

    private static boolean rangeAvailable(InetAddress loopback, int base, int count) {
        for (int i = 0; i < count; i++) {
            try (ServerSocket tcp = new ServerSocket(base + i, 1, loopback);
                 DatagramSocket udp = new DatagramSocket(null)) {
                udp.bind(new InetSocketAddress(loopback, base + i));
            } catch (IOException e) {
                return false;
            }
        }
        return true;
    }
}
