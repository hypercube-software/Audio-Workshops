package com.hypercube.workshop.midiworkshop.api.ports.remote.client.transport;

import com.hypercube.workshop.midiworkshop.api.errors.RemoteDeviceError;
import com.hypercube.workshop.midiworkshop.api.ports.remote.client.NetworkClientSession;
import com.hypercube.workshop.midiworkshop.api.ports.remote.msg.NetWorkMessageOrigin;
import com.hypercube.workshop.midiworkshop.api.ports.remote.msg.NetworkMessage;
import com.hypercube.workshop.midiworkshop.api.ports.remote.msg.OpenSesssionNetworkMessage;
import com.hypercube.workshop.midiworkshop.api.ports.remote.websocket.MidiWebSocketClient;
import com.hypercube.workshop.midiworkshop.api.ports.remote.websocket.MidiWebSocketClientFactory;
import com.hypercube.workshop.midiworkshop.api.ports.remote.websocket.MidiWebSocketListener;
import com.hypercube.workshop.midiworkshop.api.ports.remote.websocket.MidiWebSocketSession;
import lombok.extern.slf4j.Slf4j;

import java.net.URI;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Client transport multiplexing every synthesizer session of one MPM server over a single
 * WebSocket. The physical connection is owned by the transport; sessions are virtual and
 * identified by their {@code networkId}.
 */
@Slf4j
public class WebSocketTransport extends AbstractMidiTransport {
    private static final long CONNECT_TIMEOUT_SECONDS = 10;
    private static final long RECONNECT_DELAY_MS = 500;

    private final MidiWebSocketClientFactory clientFactory;
    private final boolean tls;
    private final String path;

    private final Object stateLock = new Object();
    private final Object connectionLock = new Object();
    private MidiWebSocketClient currentClient;
    private MidiWebSocketSession currentSocket;
    private boolean connected;
    private boolean reconnecting;
    private long generation;
    private PendingConnect pendingConnect;

    public WebSocketTransport(String host, int port, MidiWebSocketClientFactory clientFactory, String path, boolean tls) {
        super(host, port);
        this.clientFactory = clientFactory;
        this.path = path == null || path.isBlank() ? "/mpm" : path;
        this.tls = tls;
    }

    @Override
    protected NetWorkMessageOrigin origin() {
        return NetWorkMessageOrigin.WEBSOCKET;
    }

    @Override
    protected AbstractMidiSession createSession(SessionParameters parameters, MidiSessionListener listener) {
        return new WebSocketSession(this, parameters, listener);
    }

    public URI endpointUri() {
        String scheme = tls ? "wss" : "ws";
        String normalizedPath = path.startsWith("/") ? path : "/" + path;
        String hostPart = host.contains(":") && !host.startsWith("[") ? "[" + host + "]" : host;
        return URI.create("%s://%s:%d%s".formatted(scheme, hostPart, port, normalizedPath));
    }

    public boolean isConnected() {
        synchronized (stateLock) {
            return connected && currentSocket != null && currentSocket.isOpen();
        }
    }

    long currentGeneration() {
        synchronized (stateLock) {
            return generation;
        }
    }

    /**
     * Called by {@link WebSocketSession#open()}: connect if needed, then send OPEN_SESSION for
     * the new session (or for every active session after a fresh connection).
     */
    void openSessionOnConnection(WebSocketSession session) {
        synchronized (connectionLock) {
            boolean needConnect;
            synchronized (stateLock) {
                needConnect = !connected;
            }
            if (needConnect) {
                connectOnce();
            }
            boolean freshConnection = needConnect;
            if (freshConnection) {
                sendOpenForAllSessions();
            } else {
                sendOpen(session);
            }
        }
    }

    private void sendOpenForAllSessions() {
        for (AbstractMidiSession session : sessions.values()) {
            if (!(session instanceof WebSocketSession ws) || ws.closed.get()) {
                continue;
            }
            synchronized (stateLock) {
                ws.resetClientSession();
            }
            sendOpen(ws);
        }
    }

    private void sendOpen(WebSocketSession session) {
        if (session.closed.get() || session.terminal.get()) {
            return;
        }
        sendForSession(session, new OpenSesssionNetworkMessage(NetWorkMessageOrigin.WEBSOCKET,
                session.getNetworkId(), session.password));
    }

    private void connectOnce() {
        long connectGeneration;
        PendingConnect pending;
        MidiWebSocketClient client;
        synchronized (stateLock) {
            connectGeneration = ++generation;
            pending = new PendingConnect(connectGeneration);
            pendingConnect = pending;
            client = clientFactory.create();
            currentClient = client;
            currentSocket = null;
            connected = false;
        }
        URI uri = endpointUri();
        log.info("Open WebSocket connection towards {}...", uri);
        ConnectionListener listener = new ConnectionListener(connectGeneration, pending);
        try {
            client.connect(uri, Map.of(), listener);
            if (!pending.latch.await(CONNECT_TIMEOUT_SECONDS, TimeUnit.SECONDS)) {
                throw new RemoteDeviceError("Timed out connecting WebSocket to " + uri, null);
            }
            if (pending.error != null || pending.session == null) {
                Throwable error = pending.error;
                throw new RemoteDeviceError("Unable to connect WebSocket to " + uri
                        + (error == null ? "" : ": " + error.getMessage()), error);
            }
        } catch (InterruptedException e) {
            Thread.currentThread()
                    .interrupt();
            client.close();
            throw new RemoteDeviceError("Interrupted while connecting WebSocket to " + uri, e);
        } catch (RuntimeException e) {
            client.close();
            synchronized (stateLock) {
                if (connectGeneration == generation) {
                    currentClient = null;
                    currentSocket = null;
                    connected = false;
                }
            }
            throw e;
        } finally {
            synchronized (stateLock) {
                if (pendingConnect == pending) {
                    pendingConnect = null;
                }
            }
        }
        log.info("WebSocket connection established to {}", uri);
    }

    void sendForSession(WebSocketSession session, NetworkMessage message) {
        MidiWebSocketSession socket;
        synchronized (stateLock) {
            if (!connected || currentSocket == null) {
                return;
            }
            socket = currentSocket;
        }
        byte[] payload = message.serialize();
        try {
            synchronized (socket) {
                socket.sendBinary(payload);
            }
        } catch (RuntimeException e) {
            onConnectionLost(currentGeneration());
            throw e;
        }
    }

    void onConnectionLost(long lostGeneration) {
        MidiWebSocketClient client;
        synchronized (stateLock) {
            if (lostGeneration != generation || !connected) {
                return;
            }
            connected = false;
            client = currentClient;
        }
        if (client != null) {
            try {
                client.close();
            } catch (RuntimeException ignored) {
            }
        }
        scheduleReconnect();
    }

    private void scheduleReconnect() {
        synchronized (stateLock) {
            if (reconnecting || sessions.isEmpty()) {
                return;
            }
            reconnecting = true;
        }
        Thread thread = new Thread(this::reconnectLoop, "WebSocketTransport-reconnect-" + endpoint());
        thread.setDaemon(true);
        thread.start();
    }

    private void reconnectLoop() {
        try {
            while (!sessions.isEmpty()) {
                try {
                    Thread.sleep(RECONNECT_DELAY_MS);
                } catch (InterruptedException e) {
                    Thread.currentThread()
                            .interrupt();
                    return;
                }
                if (sessions.isEmpty()) {
                    return;
                }
                synchronized (connectionLock) {
                    boolean needConnect;
                    synchronized (stateLock) {
                        needConnect = !connected;
                    }
                    if (needConnect) {
                        try {
                            log.info("Reconnecting WebSocket to {}...", endpointUri());
                            connectOnce();
                        } catch (RuntimeException e) {
                            log.debug("Unable to reconnect WebSocket to {}: {}", endpointUri(), e.getMessage());
                            continue;
                        }
                    }
                    try {
                        sendOpenForAllSessions();
                        log.info("WebSocket reconnected to {}", endpointUri());
                        return;
                    } catch (RuntimeException e) {
                        log.debug("WebSocket reconnected to {} but the sessions could not be reopened: {}",
                                endpointUri(), e.getMessage());
                    }
                }
            }
        } finally {
            synchronized (stateLock) {
                reconnecting = false;
            }
            // A loss could have happened while the flag was being cleared.
            if (!sessions.isEmpty() && !isConnected()) {
                scheduleReconnect();
            }
        }
    }

    @Override
    protected void onNoSessions() {
        MidiWebSocketClient client;
        MidiWebSocketSession socket;
        synchronized (connectionLock) {
            synchronized (stateLock) {
                generation++;
                connected = false;
                client = currentClient;
                socket = currentSocket;
                currentClient = null;
                currentSocket = null;
            }
            if (socket != null) {
                try {
                    socket.close();
                } catch (RuntimeException ignored) {
                }
            }
            if (client != null) {
                try {
                    client.close();
                } catch (RuntimeException ignored) {
                }
            }
        }
    }

    @Override
    public synchronized void close() {
        super.close();
    }

    private final class ConnectionListener implements MidiWebSocketListener {
        private final long listenerGeneration;
        private final PendingConnect pending;

        private ConnectionListener(long listenerGeneration, PendingConnect pending) {
            this.listenerGeneration = listenerGeneration;
            this.pending = pending;
        }

        @Override
        public void onOpen(MidiWebSocketSession session) {
            synchronized (stateLock) {
                if (listenerGeneration != generation) {
                    session.close();
                    return;
                }
                currentSocket = session;
                connected = true;
                pending.session = session;
            }
            pending.latch.countDown();
        }

        @Override
        public void onBinary(MidiWebSocketSession session, byte[] payload) {
            synchronized (stateLock) {
                if (session != currentSocket || listenerGeneration != generation) {
                    return;
                }
            }
            try {
                NetworkMessage message = NetworkMessage.deserialize(NetWorkMessageOrigin.WEBSOCKET, payload);
                AbstractMidiSession target = sessions.get(message.getNetworkId());
                if (target != null) {
                    target.handleInbound(message);
                } else {
                    log.debug("Ignore WebSocket message {} for unknown networkId {}", message.getType(), message.getHexNetworkId());
                }
            } catch (RuntimeException e) {
                log.warn("Invalid WebSocket message from {}: {}", endpointUri(), e.getMessage());
            }
        }

        @Override
        public void onClose(MidiWebSocketSession session) {
            boolean established;
            synchronized (stateLock) {
                if (session != currentSocket || listenerGeneration != generation) {
                    return;
                }
                established = pending.session != null;
                if (!established) {
                    connected = false;
                }
            }
            pending.error = new RemoteDeviceError("WebSocket connection closed during connect", null);
            pending.latch.countDown();
            if (established) {
                onConnectionLost(listenerGeneration);
            }
        }

        @Override
        public void onError(MidiWebSocketSession session, Throwable error) {
            boolean established;
            synchronized (stateLock) {
                if (listenerGeneration != generation) {
                    return;
                }
                if (session != null && currentSocket != null && session != currentSocket) {
                    return;
                }
                established = pending.session != null;
                if (!established) {
                    connected = false;
                }
            }
            pending.error = error == null ? new RemoteDeviceError("WebSocket connection failed", null) : error;
            pending.latch.countDown();
            if (established) {
                onConnectionLost(listenerGeneration);
            }
        }
    }

    private static final class PendingConnect {
        private final long generation;
        private final CountDownLatch latch = new CountDownLatch(1);
        private volatile MidiWebSocketSession session;
        private volatile Throwable error;

        private PendingConnect(long generation) {
            this.generation = generation;
        }
    }
}
