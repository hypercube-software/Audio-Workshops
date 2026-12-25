package com.hypercube.mpm.sonobus.tunnel.core;

import com.hypercube.mpm.sonobus.tunnel.aoo.AooPeerJoinRewriter;
import com.hypercube.mpm.sonobus.tunnel.aoo.PeerBindingHandler;
import com.hypercube.mpm.sonobus.tunnel.net.UdpSocketFactory;
import com.hypercube.mpm.sonobus.tunnel.protocol.FrameType;
import com.hypercube.mpm.sonobus.tunnel.protocol.OscAooCodec;
import com.hypercube.mpm.sonobus.tunnel.protocol.PeerBindInfo;
import com.hypercube.mpm.sonobus.tunnel.protocol.TunnelFrame;
import com.hypercube.mpm.sonobus.tunnel.protocol.TunnelFrameCodec;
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
 * Local end of one tunnel session (MPM client side, next to the SonoBus instance that connects
 * to the connection server through the tunnel). Frames are sent on the shared MPM WebSocket via
 * the {@link TunnelSender}; closing the session never closes that shared WebSocket.
 */
@Slf4j
public class LocalTunnelSession {
    private static final int TCP_CHUNK_SIZE = 16 * 1024;
    private static final int UDP_MAX_SIZE = 65535;

    private final Socket clientSocket;
    private final SonoBusTunnelConfig config;
    private final TunnelSender sender;
    private final LocalTunnelOwner owner;
    private final UdpSocketFactory udpSocketFactory;
    private final AooPeerJoinRewriter rewriter;
    private final Map<Integer, LocalPeerSocket> peerSockets = new ConcurrentHashMap<>();
    private final AtomicBoolean closed = new AtomicBoolean();
    private final CountDownLatch sessionOpenAck = new CountDownLatch(1);
    private final Object clientWriteLock = new Object();

    private volatile InetSocketAddress controlClientAddress;
    private volatile boolean sessionReady;
    private volatile boolean localEof;
    private volatile boolean remoteEof;

    public LocalTunnelSession(Socket clientSocket,
                              SonoBusTunnelConfig config,
                              TunnelFrameCodec codec,
                              OscAooCodec oscCodec,
                              UdpSocketFactory udpSocketFactory,
                              TunnelSender sender,
                              LocalTunnelOwner owner) {
        this.clientSocket = clientSocket;
        this.config = config;
        this.sender = sender;
        this.owner = owner;
        this.udpSocketFactory = udpSocketFactory;
        this.rewriter = config.aooRewrite()
                ? new AooPeerJoinRewriter(config.advertiseHost(), oscCodec, new PeerBindingHandler() {
                    @Override
                    public int bindPeer(String group, String user, String publicHost, int publicPort,
                                        String localHost, int localPort) {
                        return bindLocalPeer(new PeerBindInfo(publicHost, publicPort, localHost, localPort));
                    }

                    @Override
                    public void unbindPeer(int peerPort) {
                        unbindLocalPeer(peerPort);
                    }
                })
                : null;
    }

    public boolean isOpen() {
        return !closed.get();
    }

    public boolean isReady() {
        return sessionReady && !closed.get();
    }

    /**
     * Called when the server acknowledges the SESSION_OPEN frame of this local connection.
     */
    public void onSessionOpenAck() {
        sessionReady = true;
        sessionOpenAck.countDown();
    }

    private boolean awaitSessionOpenAck(long timeoutMs) throws InterruptedException {
        boolean acknowledged = sessionOpenAck.await(timeoutMs, TimeUnit.MILLISECONDS);
        return acknowledged && sessionReady && !closed.get();
    }

    // ------------------------------------------------------------------ client SonoBus -> tunnel

    /**
     * Waits for the shared WebSocket to be usable, opens a fresh tunnel session and pumps bytes
     * read from the local SonoBus TCP connection into the tunnel.
     */
    public void pumpClientToWebSocket() {
        try {
            if (!sender.awaitOpen(config.connectTimeoutMs())) {
                close("tunnel WebSocket is not ready");
                return;
            }
        } catch (InterruptedException e) {
            Thread.currentThread()
                    .interrupt();
            close("interrupted while waiting for the tunnel WebSocket");
            return;
        }
        if (!sendFrame(TunnelFrame.sessionOpen())) {
            return;
        }
        try {
            if (!awaitSessionOpenAck(config.connectTimeoutMs())) {
                close("tunnel session was not acknowledged");
                return;
            }
        } catch (InterruptedException e) {
            Thread.currentThread()
                    .interrupt();
            close("interrupted while waiting for the tunnel session acknowledgement");
            return;
        }
        byte[] buffer = new byte[TCP_CHUNK_SIZE];
        try {
            InputStream in = clientSocket.getInputStream();
            int read;
            while (!closed.get() && (read = in.read(buffer)) != -1) {
                if (read > 0) {
                    log.debug("TCP SonoBus->ws {} bytes", read);
                    if (!sendFrame(TunnelFrame.tcpData(Arrays.copyOf(buffer, read)))) {
                        return;
                    }
                }
            }
            if (!closed.get()) {
                localEof = true;
                sendFrame(TunnelFrame.tcpClose());
                closeIfBothSidesEof();
            }
        } catch (IOException e) {
            if (!closed.get()) {
                log.debug("Local TCP read from SonoBus failed: {}", e.getMessage());
                close("local TCP read failed: " + e.getMessage());
            }
        }
    }

    /**
     * Called by the UDP server socket loop for each datagram received from SonoBus on the
     * local server port.
     */
    public void onServerDatagram(InetSocketAddress source, byte[] payload) {
        controlClientAddress = source;
        sendFrame(TunnelFrame.udpControl(payload));
    }

    // ------------------------------------------------------------------ tunnel -> client SonoBus

    public void onFrame(TunnelFrame frame) {
        if (closed.get()) {
            return;
        }
        try {
            switch (frame.getType()) {
                case TCP_DATA -> handleTcpData(frame.getPayload());
                case TCP_CLOSE -> handleTcpCloseFromServer();
                case UDP_CTRL -> handleUdpControl(frame.getPayload());
                case PEER_DATA -> handlePeerData(frame.getFlowId(), frame.getPayload());
                case ERROR -> log.warn("Tunnel server error: {}",
                        new String(frame.getPayload(), StandardCharsets.UTF_8));
                default -> log.warn("Unexpected frame type from server: {}", frame.getType());
            }
        } catch (RuntimeException e) {
            log.warn("Failed to handle {} frame: {}", frame.getType(), e.getMessage());
        }
    }

    public boolean sendFrame(TunnelFrame frame) {
        if (closed.get()) {
            return false;
        }
        boolean sent;
        try {
            sent = sender.send(frame);
        } catch (RuntimeException e) {
            sent = false;
        }
        if (!sent) {
            close("WebSocket send failed");
            return false;
        }
        return true;
    }

    public synchronized void close(String reason) {
        if (!closed.compareAndSet(false, true)) {
            return;
        }
        log.debug("Closing local tunnel session: {}", reason);
        sessionOpenAck.countDown();
        // Tell the server to release its tunnelled TCP connection and peer flows while keeping
        // the shared WebSocket open, so a new SonoBus connection can start a fresh session.
        try {
            sender.send(TunnelFrame.sessionClose());
        } catch (RuntimeException ignored) {
            // the shared WebSocket may already be closed
        }
        for (LocalPeerSocket holder : peerSockets.values()) {
            holder.getSocket()
                    .close();
        }
        peerSockets.clear();
        try {
            clientSocket.close();
        } catch (IOException ignored) {
            // best effort
        }
        owner.onSessionClosed(this);
    }

    // ------------------------------------------------------------------ TCP with SonoBus

    private void handleTcpData(byte[] payload) {
        byte[] data = rewriter != null ? rewriter.rewrite(payload) : payload;
        writeToClient(data);
    }

    private void writeToClient(byte[] data) {
        if (data == null || data.length == 0) {
            return;
        }
        synchronized (clientWriteLock) {
            if (closed.get()) {
                return;
            }
            try {
                OutputStream out = clientSocket.getOutputStream();
                out.write(data);
                out.flush();
                log.debug("TCP ws->SonoBus {} bytes", data.length);
            } catch (IOException e) {
                close("local TCP write failed: " + e.getMessage());
            }
        }
    }

    private void handleTcpCloseFromServer() {
        remoteEof = true;
        if (rewriter != null) {
            // Forward a trailing incomplete packet verbatim (does not go through the rewriter again).
            writeToClient(rewriter.flush());
        }
        try {
            clientSocket.shutdownOutput();
        } catch (IOException e) {
            log.debug("Error shutting down local TCP output: {}", e.getMessage());
        }
        closeIfBothSidesEof();
    }

    private void closeIfBothSidesEof() {
        if (localEof && remoteEof) {
            close("TCP stream closed in both directions");
        }
    }

    // ------------------------------------------------------------------ UDP control with SonoBus

    private void handleUdpControl(byte[] payload) {
        InetSocketAddress target = controlClientAddress;
        if (target == null) {
            log.debug("Dropping UDP control reply: local SonoBus UDP address is not known yet");
            return;
        }
        owner.sendServerUdpReply(target, payload);
    }

    // ------------------------------------------------------------------ peer flows

    private int bindLocalPeer(PeerBindInfo original) {
        // Scan the configured range and reuse ports released by peers that left or by a
        // previous tunnel session; bind failures (port used by another process) are skipped.
        int basePort = config.peerPort();
        int maxAttempts = Math.max(1, config.maxPeerPorts());
        for (int offset = 0; offset < maxAttempts; offset++) {
            int port = basePort + offset;
            if (port > 65535) {
                break;
            }
            if (peerSockets.containsKey(port)) {
                continue;
            }
            DatagramSocket socket;
            try {
                socket = udpSocketFactory.open(new InetSocketAddress(config.localHost(), port));
            } catch (SocketException e) {
                log.debug("Local peer UDP port {} unavailable: {}", port, e.getMessage());
                continue;
            }

            LocalPeerSocket holder = new LocalPeerSocket(port, socket);
            holder.setClientAddress(controlClientAddress);
            peerSockets.put(port, holder);

            // PEER_BIND must reach the remote side before the rewritten PEER_JOIN reaches SonoBus.
            if (!sendFrame(TunnelFrame.peerBind(port, original))) {
                peerSockets.remove(port);
                socket.close();
                throw new IllegalStateException("Cannot send PEER_BIND to the tunnel server");
            }
            Thread.ofVirtual()
                    .name("sonobus-tunnel-local-peer-" + port)
                    .start(() -> peerReadLoop(holder));
            log.info("Peer UDP flow {} ready: SonoBus uses {}:{} -> real peer {}:{} / {}:{}",
                    port, config.advertiseHost(), port,
                    original.getPublicHost(), original.getPublicPort(),
                    original.getLocalHost(), original.getLocalPort());
            return port;
        }
        throw new IllegalStateException("No free local UDP peer port in range " + config.peerPort()
                + ".." + Math.min(65535, config.peerPort() + maxAttempts - 1));
    }

    private void unbindLocalPeer(int peerPort) {
        LocalPeerSocket holder = peerSockets.remove(peerPort);
        if (holder != null) {
            holder.getSocket()
                    .close();
        }
        sendFrame(TunnelFrame.peerUnbind(peerPort));
    }

    private void peerReadLoop(LocalPeerSocket holder) {
        byte[] buffer = new byte[UDP_MAX_SIZE];
        try {
            while (!closed.get()) {
                DatagramPacket packet = new DatagramPacket(buffer, buffer.length);
                holder.getSocket()
                        .receive(packet);
                InetSocketAddress source = (InetSocketAddress) packet.getSocketAddress();
                holder.setClientAddress(source);
                byte[] payload = Arrays.copyOf(packet.getData(), packet.getLength());
                if (!sendFrame(TunnelFrame.of(FrameType.PEER_DATA, holder.getFlowId(), payload))) {
                    return;
                }
            }
        } catch (IOException e) {
            if (!closed.get()) {
                log.debug("Local peer UDP socket {} stopped: {}", holder.getFlowId(), e.getMessage());
            }
        }
    }

    private void handlePeerData(int flowId, byte[] payload) {
        LocalPeerSocket holder = peerSockets.get(flowId);
        if (holder == null) {
            log.debug("Peer data for unknown local flow {}", flowId);
            return;
        }
        InetSocketAddress target = holder.getClientAddress();
        if (target == null) {
            target = controlClientAddress;
        }
        if (target == null) {
            log.debug("Dropping peer data on flow {}: local SonoBus UDP address is unknown", flowId);
            return;
        }
        try {
            holder.getSocket()
                    .send(new DatagramPacket(payload, payload.length, target));
        } catch (IOException e) {
            log.debug("Cannot relay peer datagram to SonoBus on flow {}: {}", flowId, e.getMessage());
        }
    }
}
