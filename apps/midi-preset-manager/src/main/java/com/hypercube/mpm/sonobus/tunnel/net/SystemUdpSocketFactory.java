package com.hypercube.mpm.sonobus.tunnel.net;

import org.springframework.stereotype.Component;

import java.net.DatagramSocket;
import java.net.InetSocketAddress;
import java.net.SocketException;

@Component
public class SystemUdpSocketFactory implements UdpSocketFactory {
    private static final int BUFFER_SIZE = 1024 * 1024;

    @Override
    public DatagramSocket open(InetSocketAddress bindAddress) throws SocketException {
        DatagramSocket socket = new DatagramSocket(null);
        try {
            socket.setReuseAddress(false);
            trySetBufferSizes(socket);
            socket.bind(bindAddress);
            return socket;
        } catch (SocketException e) {
            socket.close();
            throw e;
        }
    }

    private static void trySetBufferSizes(DatagramSocket socket) {
        try {
            socket.setReceiveBufferSize(BUFFER_SIZE);
            socket.setSendBufferSize(BUFFER_SIZE);
        } catch (SocketException ignored) {
            // keep OS defaults
        }
    }
}
