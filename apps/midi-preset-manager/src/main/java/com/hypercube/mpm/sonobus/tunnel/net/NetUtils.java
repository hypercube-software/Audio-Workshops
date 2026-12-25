package com.hypercube.mpm.sonobus.tunnel.net;

import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.UnknownHostException;

public final class NetUtils {
    private NetUtils() {
    }

    /**
     * Resolves a host to an {@link InetSocketAddress}, preferring IPv4 because SonoBus/AOO is IPv4 only.
     */
    public static InetSocketAddress resolveIpv4(String host, int port) {
        try {
            InetAddress[] addresses = InetAddress.getAllByName(host);
            InetAddress chosen = addresses[0];
            for (InetAddress address : addresses) {
                if (address instanceof Inet4Address) {
                    chosen = address;
                    break;
                }
            }
            return new InetSocketAddress(chosen, port);
        } catch (UnknownHostException e) {
            throw new IllegalArgumentException("Cannot resolve host '" + host + "'", e);
        }
    }
}
