package com.hypercube.mpm.app;

import com.hypercube.mpm.app.websocket.SpringMpmWebSocketHandler;
import com.hypercube.mpm.sonobus.tunnel.net.SystemTcpSocketFactory;
import com.hypercube.mpm.sonobus.tunnel.net.SystemUdpSocketFactory;
import com.hypercube.mpm.sonobus.tunnel.protocol.FrameType;
import com.hypercube.mpm.sonobus.tunnel.protocol.OscAooCodec;
import com.hypercube.mpm.sonobus.tunnel.protocol.TunnelFrame;
import com.hypercube.mpm.sonobus.tunnel.protocol.TunnelFrameCodec;
import com.hypercube.workshop.midiworkshop.api.ports.remote.websocket.MidiWebSocketSession;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.SocketAddress;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

/**
 * Server-side tunnel robustness: heartbeat timeout releases the SonoBus TCP connection, heartbeats
 * keep an idle tunnel alive, and a reconnection with the same client id evicts the previous
 * tunnel immediately.
 */
class SonoBusTunnelServerServiceTest {
    private static final String SESSION = "phonic-garden";
    private static final String PASSWORD = "secret";

    private final TunnelFrameCodec codec = new TunnelFrameCodec();
    private final OscAooCodec oscCodec = new OscAooCodec();
    private SonoBusTunnelServerService service;
    private FakeTarget target;

    @BeforeEach
    void setUp() throws Exception {
        target = FakeTarget.start();
        service = new SonoBusTunnelServerService(codec, oscCodec,
                new SystemTcpSocketFactory(), new SystemUdpSocketFactory(),
                mock(SpringMpmWebSocketHandler.class));
    }

    @AfterEach
    void tearDown() {
        if (service != null) {
            service.stop();
        }
        if (target != null) {
            target.close();
        }
    }

    @Test
    void heartbeatTimeoutClosesTunnelAndReleasesSonoBusConnection() throws Exception {
        service.setHeartbeatTimings(250, 25);
        service.start(SESSION, PASSWORD, "127.0.0.1", target.port());
        TestSession session = new TestSession("ws-1");
        openSession(session, "client-1");
        await(() -> target.activeConnections() == 1, 2000);
        assertThat(target.activeConnections()).isEqualTo(1);

        await(() -> target.activeConnections() == 0, 3000);
        assertThat(target.activeConnections()).isZero();
        await(() -> !session.isOpen(), 1000);
        assertThat(session.isOpen()).isFalse();
    }

    @Test
    void tunnelPingKeepsAnIdleSessionAlive() throws Exception {
        service.setHeartbeatTimings(350, 25);
        service.start(SESSION, PASSWORD, "127.0.0.1", target.port());
        TestSession session = new TestSession("ws-1");
        openSession(session, "client-1");

        for (int i = 0; i < 8; i++) {
            Thread.sleep(100);
            send(session, TunnelFrame.ping());
        }
        assertThat(session.isOpen()).isTrue();
        assertThat(target.activeConnections()).isEqualTo(1);
        assertThat(session.frames()).anyMatch(frame -> frame.getType() == FrameType.PONG);

        // Stop pinging: the watchdog must now close the tunnel.
        await(() -> target.activeConnections() == 0, 3000);
        assertThat(target.activeConnections()).isZero();
        await(() -> !session.isOpen(), 1000);
    }

    @Test
    void reconnectWithSameClientIdEvictsPreviousTunnel() throws Exception {
        service.setHeartbeatTimings(10_000, 50);
        service.start(SESSION, PASSWORD, "127.0.0.1", target.port());
        TestSession first = new TestSession("ws-1");
        openSession(first, "client-1");
        await(() -> target.activeConnections() == 1, 2000);
        assertThat(target.activeConnections()).isEqualTo(1);

        TestSession second = new TestSession("ws-2");
        send(second, TunnelFrame.hello(SESSION, PASSWORD, "client-1"));
        await(() -> !first.isOpen(), 2000);
        assertThat(first.isOpen()).isFalse();
        await(() -> target.activeConnections() == 0, 2000);
        assertThat(target.activeConnections()).isZero();

        send(second, TunnelFrame.sessionOpen());
        await(() -> target.activeConnections() == 1, 2000);
        assertThat(target.activeConnections()).isEqualTo(1);
        assertThat(second.isOpen()).isTrue();
    }

    @Test
    void serverStopClosesTunnelWithoutClosingSharedWebSocket() throws Exception {
        service.setHeartbeatTimings(10_000, 50);
        service.start(SESSION, PASSWORD, "127.0.0.1", target.port());
        TestSession session = new TestSession("ws-1");
        openSession(session, "client-1");
        await(() -> target.activeConnections() == 1, 2000);

        // Stopping the tunnel server must release the SonoBus TCP connection but keep the shared
        // MPM WebSocket open so NetworkServer can still send CLOSE_SESSION to the client.
        service.stop();

        await(() -> target.activeConnections() == 0, 2000);
        assertThat(target.activeConnections()).isZero();
        assertThat(session.isOpen()).isTrue();
    }

    @Test
    void differentClientIdsCoexist() throws Exception {
        service.setHeartbeatTimings(10_000, 50);
        service.start(SESSION, PASSWORD, "127.0.0.1", target.port());
        TestSession first = new TestSession("ws-1");
        openSession(first, "client-1");
        TestSession second = new TestSession("ws-2");
        openSession(second, "client-2");
        await(() -> target.activeConnections() == 2, 2000);
        assertThat(target.activeConnections()).isEqualTo(2);
        assertThat(first.isOpen()).isTrue();
        assertThat(second.isOpen()).isTrue();
    }

    private void openSession(TestSession session, String clientId) throws Exception {
        send(session, TunnelFrame.hello(SESSION, PASSWORD, clientId));
        send(session, TunnelFrame.sessionOpen());
    }

    private void send(TestSession session, TunnelFrame frame) {
        service.onBinary(session, codec.encode(frame));
    }

    private static void await(Check condition, long timeoutMs) throws InterruptedException {
        long deadline = System.currentTimeMillis() + timeoutMs;
        while (!condition.test() && System.currentTimeMillis() < deadline) {
            Thread.sleep(10);
        }
    }

    @FunctionalInterface
    private interface Check {
        boolean test();
    }

    private final class TestSession implements MidiWebSocketSession {
        private final String id;
        private final List<TunnelFrame> frames = new CopyOnWriteArrayList<>();
        private final AtomicBoolean open = new AtomicBoolean(true);
        private final CountDownLatch closed = new CountDownLatch(1);

        private TestSession(String id) {
            this.id = id;
        }

        List<TunnelFrame> frames() {
            return frames;
        }

        @Override
        public String id() {
            return id;
        }

        @Override
        public SocketAddress remoteAddress() {
            return null;
        }

        @Override
        public boolean isOpen() {
            return open.get();
        }

        @Override
        public void sendBinary(byte[] payload) {
            frames.add(codec.decode(payload));
        }

        @Override
        public void close() {
            open.set(false);
            closed.countDown();
        }
    }

    /**
     * Minimal TCP target counting active connections (the SonoBus connection server stand-in).
     */
    private static final class FakeTarget implements AutoCloseable {
        private final ServerSocket serverSocket;
        private final AtomicInteger active = new AtomicInteger();

        private FakeTarget(ServerSocket serverSocket) {
            this.serverSocket = serverSocket;
        }

        static FakeTarget start() throws IOException {
            ServerSocket socket = new ServerSocket(0, 16, InetAddress.getLoopbackAddress());
            FakeTarget target = new FakeTarget(socket);
            Thread.ofVirtual()
                    .name("fake-sonobus-target-accept")
                    .start(target::acceptLoop);
            return target;
        }

        int port() {
            return serverSocket.getLocalPort();
        }

        int activeConnections() {
            return active.get();
        }

        private void acceptLoop() {
            while (!serverSocket.isClosed()) {
                try {
                    Socket socket = serverSocket.accept();
                    active.incrementAndGet();
                    Thread.ofVirtual()
                            .name("fake-sonobus-target-conn")
                            .start(() -> handle(socket));
                } catch (IOException e) {
                    return;
                }
            }
        }

        private void handle(Socket socket) {
            try (socket) {
                InputStream in = socket.getInputStream();
                while (in.read() != -1) {
                    // keep the connection open until the tunnel closes it
                }
            } catch (IOException ignored) {
                // connection closed
            } finally {
                active.decrementAndGet();
            }
        }

        @Override
        public void close() {
            try {
                serverSocket.close();
            } catch (IOException ignored) {
                // best effort
            }
        }
    }
}
