package com.hypercube.workshop.midiworkshop.api.ports.remote.server;

import com.hypercube.workshop.midiworkshop.api.ports.remote.msg.NetWorkMessageOrigin;
import com.hypercube.workshop.midiworkshop.api.ports.remote.msg.NetworkMessage;
import com.hypercube.workshop.midiworkshop.api.ports.remote.websocket.MidiWebSocketListener;
import com.hypercube.workshop.midiworkshop.api.ports.remote.websocket.MidiWebSocketServer;
import com.hypercube.workshop.midiworkshop.api.ports.remote.websocket.MidiWebSocketServerFactory;
import com.hypercube.workshop.midiworkshop.api.ports.remote.websocket.MidiWebSocketSession;
import lombok.extern.slf4j.Slf4j;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Bridges a WebSocket endpoint to the protocol engine of {@link NetworkServer}.
 * <p>Each WebSocket connection is registered as one {@link NetworkConnection} that can carry
 * several device sessions, one per {@code networkId}. The bridge contains no WebSocket library
 * dependency: the host application provides a {@link MidiWebSocketServerFactory} through the
 * SPI.</p>
 */
@Slf4j
public class WebSocketNetworkServer implements MidiWebSocketListener, AutoCloseable {
    private final NetworkServer networkServer;
    private final MidiWebSocketServerFactory serverFactory;
    private final Map<MidiWebSocketSession, ConnectedPeer> peers = new ConcurrentHashMap<>();
    private final AtomicBoolean active = new AtomicBoolean(false);
    private volatile MidiWebSocketServer webSocketServer;

    private record ConnectedPeer(WebSocketConnection connection, NetworkServerConnection handle) {
    }

    public WebSocketNetworkServer(NetworkServer networkServer, MidiWebSocketServerFactory serverFactory) {
        this.networkServer = networkServer;
        this.serverFactory = serverFactory;
    }

    /**
     * Enable the WebSocket endpoint. Standalone adapters bind {@code port}; server-integrated
     * adapters such as the Spring handler ignore it and map their existing endpoint.
     */
    public synchronized void start(int port) {
        if (active.getAndSet(true)) {
            return;
        }
        MidiWebSocketServer server = serverFactory.create(this);
        webSocketServer = server;
        server.start(port);
        log.info("MPM WebSocket transport enabled (requested port {})", port);
    }

    public synchronized void stop() {
        if (!active.getAndSet(false)) {
            return;
        }
        for (ConnectedPeer peer : Map.copyOf(peers).values()) {
            peer.connection().close();
            peer.handle().closed();
        }
        peers.clear();
        MidiWebSocketServer server = webSocketServer;
        webSocketServer = null;
        if (server != null) {
            try {
                server.stop();
            } catch (RuntimeException e) {
                log.warn("Error stopping WebSocket transport", e);
            }
        }
        log.info("MPM WebSocket transport disabled");
    }

    public boolean isActive() {
        return active.get();
    }

    @Override
    public void onOpen(MidiWebSocketSession session) {
        if (!active.get() || !networkServer.isListening()) {
            log.debug("Reject WebSocket {}: server is not active", session.id());
            session.close();
            return;
        }
        WebSocketConnection connection = new WebSocketConnection(session);
        NetworkServerConnection handle = networkServer.openConnection(connection);
        peers.put(session, new ConnectedPeer(connection, handle));
        log.info("WebSocket client connected: {} ({})", session.id(), session.remoteAddress());
    }

    @Override
    public void onBinary(MidiWebSocketSession session, byte[] payload) {
        ConnectedPeer peer = peers.get(session);
        if (peer == null) {
            return;
        }
        try {
            NetworkMessage message = NetworkMessage.deserialize(NetWorkMessageOrigin.WEBSOCKET, payload);
            peer.handle().receive(message);
        } catch (RuntimeException e) {
            log.warn("Invalid binary WebSocket message from {}: {}", session.id(), e.getMessage());
            session.close();
        }
    }

    @Override
    public void onClose(MidiWebSocketSession session) {
        ConnectedPeer peer = peers.remove(session);
        if (peer != null) {
            peer.handle().closed();
            log.info("WebSocket client disconnected: {}", session.id());
        }
    }

    @Override
    public void onError(MidiWebSocketSession session, Throwable error) {
        log.warn("WebSocket transport error on {}: {}", session == null ? "<none>" : session.id(),
                error == null ? "unknown error" : error.getMessage());
        if (session != null) {
            onClose(session);
            session.close();
        }
    }

    @Override
    public void close() {
        stop();
    }
}
