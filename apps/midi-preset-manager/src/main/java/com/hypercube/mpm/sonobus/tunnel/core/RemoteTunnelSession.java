package com.hypercube.mpm.sonobus.tunnel.core;

import com.hypercube.mpm.sonobus.tunnel.net.NetUtils;
import com.hypercube.mpm.sonobus.tunnel.net.TcpSocketFactory;
import com.hypercube.mpm.sonobus.tunnel.net.UdpSocketFactory;
import com.hypercube.mpm.sonobus.tunnel.protocol.FrameType;
import com.hypercube.mpm.sonobus.tunnel.protocol.PeerBindInfo;
import com.hypercube.mpm.sonobus.tunnel.protocol.TunnelFrame;
import com.hypercube.mpm.sonobus.tunnel.protocol.TunnelFrameCodec;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.SocketException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Remote end of one tunnel session (MPM server side, deployed next to SonoBus).
 * <ul>
 *     <li>Terminates the tunnelled TCP connection towards the SonoBus connection server.</li>
 *     <li>Forwards UDP control datagrams to/from the SonoBus connection server.</li>
 *     <li>Relays peer flows (audio, chat, pings) to/from the other SonoBus peer.</li>
 * </ul>
 * The session is multiplexed on the shared MPM WebSocket: closing it only releases its TCP/UDP
 * resources, never the shared WebSocket.
 */
@Slf4j
public class RemoteTunnelSession {
    private static final int TCP_CHUNK_SIZE = 16 * 1024;
    private static final int UDP_MAX_SIZE = 65535;

    @Getter
    private final String id;
    private final TunnelSender sender;
    private final SonoBusTunnelConfig config;
    private final TunnelFrameCodec codec;
    private final TcpSocketFactory tcpSocketFactory;
    private final UdpSocketFactory udpSocketFactory;
    private final InetSocketAddress serverAddress;
    private final Map<Integer, RemotePeerFlow> peerFlows = new ConcurrentHashMap<>();
    private final AtomicBoolean closed = new AtomicBoolean();
    private final CountDownLatch startLatch = new CountDownLatch(1);
    private final Object sendLock = new Object();
    private final Object targetTcpWriteLock = new Object();

    private volatile Socket targetSocket;
    private volatile DatagramSocket controlUdp;
    private volatile boolean clientEof;
    private volatile boolean targetEof;

    public RemoteTunnelSession(String id,
                               TunnelSender sender,
                               SonoBusTunnelConfig config,
                               TunnelFrameCodec codec,
                               TcpSocketFactory tcpSocketFactory,
                               UdpSocketFactory udpSocketFactory) {
        this.id = id;
        this.sender = sender;
        this.config = config;
        this.codec = codec;
        this.tcpSocketFactory = tcpSocketFactory;
        this.udpSocketFactory = udpSocketFactory;
        this.serverAddress = NetUtils.resolveIpv4(config.targetHost(), config.targetPort());
    }

    /**
     * Opens the TCP connection to the SonoBus connection server and starts relaying its bytes.
     */
    public void start() {
        connect();
        if (!closed.get()) {
            startReader();
        }
    }

    /**
     * Opens the TCP connection to the SonoBus connection server without starting to read from
     * it yet. Used by the server side to acknowledge a new tunnel session before any target frame
     * can be sent back to the client.
     */
    public void connect() {
        try {
            Socket socket = tcpSocketFactory.connect(serverAddress, config.connectTimeoutMs());
            if (closed.get()) {
                closeQuietly(socket);
                return;
            }
            targetSocket = socket;
            log.info("[{}] Tunnelled TCP connected to SonoBus target {}:{}", id,
                    serverAddress.getAddress()
                            .getHostAddress(),
                    serverAddress.getPort());
        } catch (IOException | RuntimeException e) {
            log.warn("[{}] Cannot connect to SonoBus target {}:{}: {}", id,
                    serverAddress.getAddress()
                            .getHostAddress(),
                    serverAddress.getPort(), e.getMessage());
            sendFrame(TunnelFrame.error("Cannot connect to SonoBus target " + serverAddress + ": " + e.getMessage()));
            close("target connection failed: " + e.getMessage());
        } finally {
            startLatch.countDown();
        }
    }

    /**
     * Starts the thread relaying the SonoBus connection server bytes into the tunnel.
     */
    public void startReader() {
        if (closed.get() || targetSocket == null) {
            return;
        }
        Thread.ofVirtual()
                .name("sonobus-tunnel-remote-tcp-" + id)
                .start(this::readTargetLoop);
    }

    public void onFrame(TunnelFrame frame) {
        // The local side may send frames as soon as the WebSocket handshake is complete,
        // possibly while the target TCP connection is still being established.
        try {
            if (!startLatch.await(config.connectTimeoutMs() + 2000L, TimeUnit.MILLISECONDS)) {
                close("target connection was not established in time");
                return;
            }
        } catch (InterruptedException e) {
            Thread.currentThread()
                    .interrupt();
            close("interrupted while waiting for target connection");
            return;
        }
        if (closed.get()) {
            return;
        }
        try {
            switch (frame.getType()) {
                case TCP_DATA -> handleTcpData(frame.getPayload());
                case TCP_CLOSE -> handleTcpCloseFromClient();
                case UDP_CTRL -> handleUdpControl(frame.getPayload());
                case PEER_BIND -> handlePeerBind(frame.getFlowId(), frame.getPayload());
                case PEER_UNBIND -> handlePeerUnbind(frame.getFlowId());
                case PEER_DATA -> handlePeerData(frame.getFlowId(), frame.getPayload());
                case ERROR -> log.warn("[{}] Tunnel error frame from client: {}", id,
                        new String(frame.getPayload(), StandardCharsets.UTF_8));
                default -> log.warn("[{}] Unexpected frame type {}", id, frame.getType());
            }
        } catch (RuntimeException e) {
            log.warn("[{}] Failed to handle {} frame: {}", id, frame.getType(), e.getMessage());
        }
    }

    /**
     * Sends a frame to the local tunnel side through the shared WebSocket.
     */
    public boolean sendFrame(TunnelFrame frame) {
        boolean failed = false;
        synchronized (sendLock) {
            if (closed.get()) {
                return false;
            }
            boolean sent;
            try {
                sent = sender.isOpen() && sender.send(frame);
            } catch (RuntimeException e) {
                sent = false;
            }
            if (!sent) {
                failed = true;
            }
        }
        if (failed) {
            close("WebSocket send failed");
            return false;
        }
        return true;
    }

    public boolean isClosed() {
        return closed.get();
    }

    public void close(String reason) {
        boolean won;
        synchronized (sendLock) {
            won = closed.compareAndSet(false, true);
        }
        if (!won) {
            return;
        }
        startLatch.countDown();
        log.info("[{}] Closing remote tunnel session: {}", id, reason);
        DatagramSocket udp = controlUdp;
        controlUdp = null;
        if (udp != null) {
            udp.close();
        }
        peerFlows.clear();
        Socket tcp = targetSocket;
        targetSocket = null;
        if (tcp != null) {
            closeQuietly(tcp);
        }
    }

    // ------------------------------------------------------------------ TCP

    private void readTargetLoop() {
        Socket socket = targetSocket;
        if (socket == null) {
            return;
        }
        byte[] buffer = new byte[TCP_CHUNK_SIZE];
        try {
            InputStream in = socket.getInputStream();
            int read;
            while (!closed.get() && (read = in.read(buffer)) != -1) {
                if (read > 0) {
                    log.debug("[{}] TCP target->ws {} bytes", id, read);
                    if (!sendFrame(TunnelFrame.tcpData(Arrays.copyOf(buffer, read)))) {
                        return;
                    }
                }
            }
            if (!closed.get()) {
                targetEof = true;
                sendFrame(TunnelFrame.tcpClose());
                closeIfBothSidesEof();
            }
        } catch (IOException e) {
            if (!closed.get()) {
                log.debug("[{}] Target TCP read failed: {}", id, e.getMessage());
                close("target TCP read failed: " + e.getMessage());
            }
        }
    }

    private void handleTcpData(byte[] payload) {
        Socket socket = targetSocket;
        if (socket == null) {
            return;
        }
        try {
            synchronized (targetTcpWriteLock) {
                OutputStream out = socket.getOutputStream();
                out.write(payload);
                out.flush();
            }
            log.debug("[{}] TCP ws->target {} bytes", id, payload.length);
        } catch (IOException e) {
            close("target TCP write failed: " + e.getMessage());
        }
    }

    private void handleTcpCloseFromClient() {
        clientEof = true;
        Socket socket = targetSocket;
        if (socket != null) {
            try {
                socket.shutdownOutput();
            } catch (IOException e) {
                log.debug("[{}] Error shutting down target TCP output: {}", id, e.getMessage());
            }
        }
        closeIfBothSidesEof();
    }

    private void closeIfBothSidesEof() {
        if (clientEof && targetEof) {
            close("TCP stream closed in both directions");
        }
    }

    // ------------------------------------------------------------------ UDP control (SonoBus connection server)

    private void handleUdpControl(byte[] payload) {
        try {
            DatagramSocket udp = ensureControlUdp();
            udp.send(new DatagramPacket(payload, payload.length, serverAddress));
        } catch (IOException e) {
            log.debug("[{}] Cannot send UDP control datagram to {}: {}", id, serverAddress, e.getMessage());
        }
    }

    private DatagramSocket ensureControlUdp() throws SocketException {
        DatagramSocket udp = controlUdp;
        if (udp != null) {
            return udp;
        }
        synchronized (this) {
            if (controlUdp == null) {
                if (closed.get()) {
                    throw new SocketException("Session closed");
                }
                DatagramSocket created = udpSocketFactory.open(new InetSocketAddress(config.remoteUdpPort()));
                controlUdp = created;
                log.info("[{}] Remote UDP relay socket bound to {}", id, created.getLocalSocketAddress());
                Thread.ofVirtual()
                        .name("sonobus-tunnel-remote-udp-" + id)
                        .start(() -> readUdpLoop(created));
            }
            return controlUdp;
        }
    }

    private void readUdpLoop(DatagramSocket udp) {
        byte[] buffer = new byte[UDP_MAX_SIZE];
        try {
            while (!closed.get()) {
                DatagramPacket packet = new DatagramPacket(buffer, buffer.length);
                udp.receive(packet);
                InetSocketAddress source = (InetSocketAddress) packet.getSocketAddress();
                byte[] payload = Arrays.copyOf(packet.getData(), packet.getLength());

                if (serverAddress.equals(source)) {
                    sendFrame(TunnelFrame.udpControl(payload));
                    continue;
                }

                RemotePeerFlow flow = findPeerFlow(source);
                if (flow != null) {
                    flow.learnRealAddress(source);
                    sendFrame(TunnelFrame.peerData(flow.getFlowId(), payload));
                } else {
                    log.debug("[{}] Ignoring UDP datagram from unknown source {}", id, source);
                }
            }
        } catch (IOException e) {
            if (!closed.get()) {
                log.debug("[{}] Remote UDP relay loop stopped: {}", id, e.getMessage());
            }
        }
    }

    private RemotePeerFlow findPeerFlow(InetSocketAddress source) {
        for (RemotePeerFlow flow : peerFlows.values()) {
            if (flow.matchesSource(source)) {
                return flow;
            }
        }
        return null;
    }

    // ------------------------------------------------------------------ peers

    private void handlePeerBind(int flowId, byte[] payload) {
        PeerBindInfo info = PeerBindInfo.decode(payload);
        InetSocketAddress publicAddress = NetUtils.resolveIpv4(info.getPublicHost(), info.getPublicPort());
        InetSocketAddress localAddress = NetUtils.resolveIpv4(info.getLocalHost(), info.getLocalPort());
        peerFlows.put(flowId, new RemotePeerFlow(flowId, publicAddress, localAddress));
        try {
            ensureControlUdp();
        } catch (SocketException e) {
            log.warn("[{}] Cannot open control UDP socket for peer flow {}: {}", id, flowId, e.getMessage());
            peerFlows.remove(flowId);
            return;
        }
        log.info("[{}] Peer flow {} bound: public={} local={}", id, flowId, publicAddress, localAddress);
    }

    private void handlePeerUnbind(int flowId) {
        peerFlows.remove(flowId);
        log.info("[{}] Peer flow {} unbound", id, flowId);
    }

    private void handlePeerData(int flowId, byte[] payload) {
        RemotePeerFlow flow = peerFlows.get(flowId);
        if (flow == null) {
            log.debug("[{}] Peer data for unknown flow {}", id, flowId);
            return;
        }
        try {
            DatagramSocket udp = ensureControlUdp();
            InetSocketAddress real = flow.getRealAddress();
            if (real != null) {
                udp.send(new DatagramPacket(payload, payload.length, real));
                return;
            }
            udp.send(new DatagramPacket(payload, payload.length, flow.getPublicAddress()));
            if (!flow.getLocalAddress()
                    .equals(flow.getPublicAddress())) {
                udp.send(new DatagramPacket(payload, payload.length, flow.getLocalAddress()));
            }
        } catch (IOException e) {
            log.debug("[{}] Cannot relay peer datagram on flow {}: {}", id, flowId, e.getMessage());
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
