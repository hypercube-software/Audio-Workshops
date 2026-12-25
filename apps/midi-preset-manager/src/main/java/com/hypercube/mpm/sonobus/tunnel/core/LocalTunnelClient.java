package com.hypercube.mpm.sonobus.tunnel.core;

import com.hypercube.mpm.sonobus.tunnel.net.UdpSocketFactory;
import com.hypercube.mpm.sonobus.tunnel.protocol.OscAooCodec;
import com.hypercube.mpm.sonobus.tunnel.protocol.TunnelFrameCodec;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.io.IOException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.Arrays;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Local tunnel endpoint (MPM client side, deployed next to the SonoBus instance that connects
 * through the tunnel).
 * <p>It listens on a local TCP port and the same UDP port, which is the "connection server"
 * address configured in SonoBus. Every SonoBus TCP connection creates a local tunnel session
 * that sends its frames on the shared MPM WebSocket. Additional UDP ports are allocated on
 * demand to emulate AOO peer-to-peer endpoints so that audio and chat also go through the
 * tunnel.</p>
 */
@Slf4j
@RequiredArgsConstructor
public class LocalTunnelClient implements LocalTunnelOwner {
    private static final int UDP_MAX_SIZE = 65535;

    private final TunnelFrameCodec codec;
    private final OscAooCodec oscCodec;
    private final UdpSocketFactory udpSocketFactory;

    private final AtomicBoolean running = new AtomicBoolean();
    private final AtomicReference<LocalTunnelSession> currentSession = new AtomicReference<>();

    private volatile SonoBusTunnelConfig config;
    private volatile TunnelSender sender;
    private volatile ServerSocket tcpServer;
    private volatile DatagramSocket serverUdp;
    private volatile Thread acceptThread;
    private volatile Thread udpThread;

    public synchronized void start(SonoBusTunnelConfig config, TunnelSender sender) {
        if (!running.compareAndSet(false, true)) {
            return;
        }
        this.config = config;
        this.sender = sender;
        try {
            serverUdp = udpSocketFactory.open(new InetSocketAddress(config.localHost(), config.localPort()));
            ServerSocket ss = new ServerSocket();
            ss.setReuseAddress(true);
            ss.bind(new InetSocketAddress(config.localHost(), config.localPort()), 16);
            tcpServer = ss;
        } catch (Exception e) {
            running.set(false);
            cleanupSockets();
            throw new IllegalStateException("Cannot start the SonoBus tunnel client on " + config.localHost() + ":"
                    + config.localPort() + " (TCP+UDP): " + e.getMessage(), e);
        }
        udpThread = Thread.ofVirtual()
                .name("sonobus-tunnel-local-udp-server")
                .start(this::serverUdpLoop);
        acceptThread = Thread.ofVirtual()
                .name("sonobus-tunnel-local-tcp-accept")
                .start(this::acceptLoop);
        log.info("SonoBus tunnel client ready: local connection server {}:{}, peer UDP ports from {}, "
                        + "advertise host {}, AOO peer rewrite {}",
                config.localHost(), config.localPort(), config.peerPort(), config.advertiseHost(), config.aooRewrite());
    }

    public synchronized void stop() {
        if (!running.compareAndSet(true, false)) {
            return;
        }
        closeCurrentSession("tunnel client stopping");
        cleanupSockets();
        join(acceptThread);
        join(udpThread);
        log.info("SonoBus tunnel client stopped");
    }

    public boolean isRunning() {
        return running.get();
    }

    public int getLocalPort() {
        return config == null ? 0 : config.localPort();
    }

    public void closeCurrentSession(String reason) {
        LocalTunnelSession session = currentSession.getAndSet(null);
        if (session != null) {
            session.close(reason);
        }
    }

    public LocalTunnelSession getCurrentSession() {
        return currentSession.get();
    }

    /**
     * Dispatches a frame received from the tunnel server to the current local SonoBus session.
     */
    public void onFrame(com.hypercube.mpm.sonobus.tunnel.protocol.TunnelFrame frame) {
        LocalTunnelSession session = currentSession.get();
        if (session == null || !session.isOpen()) {
            return;
        }
        if (frame.getType() == com.hypercube.mpm.sonobus.tunnel.protocol.FrameType.SESSION_OPEN) {
            session.onSessionOpenAck();
            return;
        }
        if (!session.isReady()) {
            // Frame from a previous tunnelled session still in flight: drop it so it cannot
            // affect the new local SonoBus connection.
            return;
        }
        session.onFrame(frame);
    }

    @Override
    public void onSessionClosed(LocalTunnelSession session) {
        currentSession.compareAndSet(session, null);
    }

    @Override
    public void sendServerUdpReply(InetSocketAddress target, byte[] payload) {
        DatagramSocket udp = serverUdp;
        if (udp == null || udp.isClosed()) {
            return;
        }
        try {
            udp.send(new DatagramPacket(payload, payload.length, target));
        } catch (IOException e) {
            log.debug("Cannot send UDP reply to local SonoBus at {}: {}", target, e.getMessage());
        }
    }

    private void acceptLoop() {
        while (running.get()) {
            ServerSocket server = tcpServer;
            if (server == null) {
                break;
            }
            try {
                Socket socket = server.accept();
                socket.setTcpNoDelay(true);
                Thread.ofVirtual()
                        .name("sonobus-tunnel-local-tcp-" + socket.getPort())
                        .start(() -> handleTcpConnection(socket));
            } catch (IOException e) {
                if (running.get()) {
                    log.debug("Local TCP accept failed: {}", e.getMessage());
                }
            }
        }
    }

    private void handleTcpConnection(Socket clientSocket) {
        log.info("SonoBus TCP connection accepted from {}", clientSocket.getRemoteSocketAddress());
        SonoBusTunnelConfig currentConfig = config;
        TunnelSender currentSender = sender;
        if (currentConfig == null || currentSender == null) {
            closeQuietly(clientSocket);
            return;
        }
        LocalTunnelSession session = new LocalTunnelSession(
                clientSocket, currentConfig, codec, oscCodec, udpSocketFactory, currentSender, this);
        LocalTunnelSession previous = currentSession.getAndSet(session);
        if (previous != null && previous != session) {
            previous.close("replaced by a new local SonoBus connection");
        }
        try {
            session.pumpClientToWebSocket();
        } catch (Exception e) {
            String message = e.getMessage() != null ? e.getMessage() : e.getClass()
                    .getSimpleName();
            log.warn("Local tunnel session failed: {}", message);
            session.close("local session failure: " + message);
        }
    }

    private void serverUdpLoop() {
        byte[] buffer = new byte[UDP_MAX_SIZE];
        while (running.get()) {
            DatagramSocket udp = serverUdp;
            if (udp == null) {
                break;
            }
            try {
                DatagramPacket packet = new DatagramPacket(buffer, buffer.length);
                udp.receive(packet);
                InetSocketAddress source = (InetSocketAddress) packet.getSocketAddress();
                byte[] payload = Arrays.copyOf(packet.getData(), packet.getLength());
                LocalTunnelSession session = currentSession.get();
                if (session == null || !session.isOpen()) {
                    log.debug("Dropping UDP datagram from {}: no active tunnel session yet", source);
                    continue;
                }
                session.onServerDatagram(source, payload);
            } catch (IOException e) {
                if (running.get()) {
                    log.debug("Local UDP server loop error: {}", e.getMessage());
                } else {
                    break;
                }
            }
        }
    }

    private void cleanupSockets() {
        ServerSocket server = tcpServer;
        tcpServer = null;
        if (server != null) {
            try {
                server.close();
            } catch (IOException ignored) {
                // best effort
            }
        }
        DatagramSocket udp = serverUdp;
        serverUdp = null;
        if (udp != null) {
            udp.close();
        }
    }

    private static void join(Thread thread) {
        if (thread == null || thread == Thread.currentThread()) {
            return;
        }
        try {
            thread.join(2000);
        } catch (InterruptedException e) {
            Thread.currentThread()
                    .interrupt();
        }
    }

    private static void closeQuietly(Socket socket) {
        try {
            socket.close();
        } catch (IOException ignored) {
            // best effort
        }
    }
}
