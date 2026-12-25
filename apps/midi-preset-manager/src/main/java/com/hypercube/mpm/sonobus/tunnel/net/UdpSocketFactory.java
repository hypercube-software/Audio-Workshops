package com.hypercube.mpm.sonobus.tunnel.net;

import java.net.DatagramSocket;
import java.net.InetSocketAddress;
import java.net.SocketException;

public interface UdpSocketFactory {
    DatagramSocket open(InetSocketAddress bindAddress) throws SocketException;
}
