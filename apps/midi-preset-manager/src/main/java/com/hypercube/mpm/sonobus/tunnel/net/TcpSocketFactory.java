package com.hypercube.mpm.sonobus.tunnel.net;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.Socket;

public interface TcpSocketFactory {
    Socket connect(InetSocketAddress address, int timeoutMs) throws IOException;
}
