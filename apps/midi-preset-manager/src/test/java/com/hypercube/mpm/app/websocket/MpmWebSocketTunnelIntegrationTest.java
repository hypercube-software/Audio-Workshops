package com.hypercube.mpm.app.websocket;

import com.hypercube.mpm.api.RemoteControlApiService;
import com.hypercube.mpm.api.RemoteWebSocketConfig;
import com.hypercube.mpm.app.RemoteAccessService;
import com.hypercube.mpm.app.SonoBusTunnelClientService;
import com.hypercube.mpm.app.SonoBusTunnelServerService;
import com.hypercube.mpm.config.ClientSettings;
import com.hypercube.mpm.config.RemoteAccessSettingsService;
import com.hypercube.mpm.config.SonoBusServerMode;
import com.hypercube.mpm.sonobus.tunnel.net.SystemTcpSocketFactory;
import com.hypercube.mpm.sonobus.tunnel.net.SystemUdpSocketFactory;
import com.hypercube.mpm.sonobus.tunnel.protocol.OscAooCodec;
import com.hypercube.mpm.sonobus.tunnel.protocol.TunnelFrameCodec;
import com.hypercube.mpm.sonobus.tunnel.testsupport.TunnelTestPorts;
import com.hypercube.workshop.midiworkshop.api.ports.remote.client.transport.RemoteTransportMode;
import com.hypercube.workshop.midiworkshop.api.ports.remote.msg.NetWorkMessageOrigin;
import com.hypercube.workshop.midiworkshop.api.ports.remote.msg.NetworkMessage;
import com.hypercube.workshop.midiworkshop.api.ports.remote.msg.QuerySessionNetworkMessage;
import com.hypercube.workshop.midiworkshop.api.ports.remote.server.NetworkServer;
import com.hypercube.workshop.midiworkshop.api.ports.remote.server.NetworkServerConnection;
import com.hypercube.workshop.midiworkshop.api.ports.remote.server.WebSocketNetworkServer;
import com.hypercube.workshop.midiworkshop.api.ports.remote.websocket.MidiWebSocketClient;
import com.hypercube.workshop.midiworkshop.api.ports.remote.websocket.MidiWebSocketListener;
import com.hypercube.workshop.midiworkshop.api.ports.remote.websocket.MidiWebSocketSession;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.SocketException;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import java.util.Random;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * End-to-end test of the shared MPM WebSocket: the tunneled SonoBus TCP and UDP traffic and an
 * MPM protocol message travel on the same WebSocket to the embedded Spring endpoint, and tunnel
 * frames are rejected unless the tunnel HELLO carries the session password.
 */
class MpmWebSocketTunnelIntegrationTest {
    private static final String PASSWORD = "secret";
    private static final String SESSION = "phonic-garden";

    private final TunnelFrameCodec codec = new TunnelFrameCodec();
    private final OscAooCodec oscCodec = new OscAooCodec();
    private final List<NetworkMessage> receivedMpmMessages = new CopyOnWriteArrayList<>();
    private final List<SonoBusTunnelClientService> clients = new CopyOnWriteArrayList<>();

    private AnnotationConfigApplicationContext context;
    private RemoteControlApiService api;
    private WebSocketNetworkServer wsServer;
    private SonoBusTunnelServerService tunnelServer;
    private FakeEchoTarget target;
    private int wsPort;

    @BeforeEach
    void setUp() throws Exception {
        target = FakeEchoTarget.start();
        NetworkServer networkServer = mock(NetworkServer.class);
        when(networkServer.isListening()).thenReturn(true);
        when(networkServer.openConnection(any())).thenAnswer(invocation -> new NetworkServerConnection() {
            @Override
            public void receive(NetworkMessage message) {
                receivedMpmMessages.add(message);
            }

            @Override
            public void closed() {
                // nothing to release in this fake
            }
        });

        context = new AnnotationConfigApplicationContext();
        context.registerBean(NetworkServer.class, () -> networkServer);
        context.registerBean(RemoteAccessService.class, () -> mock(RemoteAccessService.class));
        context.registerBean(RemoteAccessSettingsService.class, () -> mock(RemoteAccessSettingsService.class));
        context.register(SpringMpmWebSocketHandler.class, SpringWebSocketServerAdapter.class,
                MpmWebSocketHub.class, SpringWebSocketClientFactory.class, RemoteWebSocketConfig.class);
        context.refresh();
        wsServer = context.getBean(WebSocketNetworkServer.class);
        SpringMpmWebSocketHandler handler = context.getBean(SpringMpmWebSocketHandler.class);

        api = new RemoteControlApiService(mock(RemoteAccessSettingsService.class), context);
        wsPort = api.start(0, "127.0.0.1");
        wsServer.start(wsPort);

        tunnelServer = new SonoBusTunnelServerService(codec, oscCodec,
                new SystemTcpSocketFactory(), new SystemUdpSocketFactory(), handler);
        tunnelServer.start(SESSION, PASSWORD, "127.0.0.1", target.port());
    }

    @AfterEach
    void tearDown() {
        for (SonoBusTunnelClientService client : clients) {
            client.stop();
        }
        clients.clear();
        if (tunnelServer != null) {
            tunnelServer.stop();
        }
        if (wsServer != null) {
            wsServer.stop();
        }
        if (api != null) {
            api.stop();
        }
        if (context != null) {
            context.close();
        }
        if (target != null) {
            target.close();
        }
    }

    @Test
    void tunnelsSonoBusTcpAndUdpAndMpmMessageOnOneWebSocket() throws Exception {
        int basePort = TunnelTestPorts.freeTcpUdpPortRange(3);
        ClientSettings settings = clientSettings(basePort, basePort + 1, PASSWORD);
        SonoBusTunnelClientService tunnelClient = startClient(settings);

        try (Socket simTcp = new Socket("127.0.0.1", basePort);
             DatagramSocket simUdp = new DatagramSocket(0, InetAddress.getLoopbackAddress())) {
            simTcp.setSoTimeout(5000);
            simTcp.setTcpNoDelay(true);
            simUdp.setSoTimeout(5000);

            // TCP control stream: the AOO stream is SLIP framed. Send a small packet then a large
            // payload spanning several tunnel frames.
            byte[] hello = "hello SonoBus".getBytes(StandardCharsets.UTF_8);
            sendSlipPacket(simTcp, hello);
            assertThat(readSlipPacket(simTcp)).isEqualTo(hello);

            byte[] big = new byte[100_000];
            new Random(42).nextBytes(big);
            byte[] bigSlip = sendSlipPacket(simTcp, big);
            byte[] echoedBig = readExactly(simTcp.getInputStream(), bigSlip.length);
            assertThat(echoedBig).isEqualTo(bigSlip);
            assertThat(echoedBig).isEqualTo(bigSlip);

            // UDP control exchange with the SonoBus connection server through the tunnel.
            InetSocketAddress localServer = new InetSocketAddress("127.0.0.1", basePort);
            byte[] request = "server-request".getBytes(StandardCharsets.UTF_8);
            simUdp.send(new DatagramPacket(request, request.length, localServer));
            DatagramPacket reply = new DatagramPacket(new byte[65535], 65535);
            simUdp.receive(reply);
            assertThat(Arrays.copyOf(reply.getData(), reply.getLength())).isEqualTo(request);
            assertThat(reply.getPort()).isEqualTo(basePort);

            // An MPM protocol message sent on the same endpoint is routed to the MPM server, not
            // to the tunnel.
            MidiWebSocketClient mpmClient = context.getBean(SpringWebSocketClientFactory.class)
                    .create();
            CountDownLatch opened = new CountDownLatch(1);
            mpmClient.connect(URI.create("ws://127.0.0.1:" + wsPort + "/mpm"), java.util.Map.of(),
                    new MidiWebSocketListener() {
                        @Override
                        public void onOpen(MidiWebSocketSession session) {
                            session.sendBinary(new QuerySessionNetworkMessage(NetWorkMessageOrigin.WEBSOCKET,
                                    PASSWORD, SESSION).serialize());
                            opened.countDown();
                        }

                        @Override
                        public void onBinary(MidiWebSocketSession session, byte[] payload) {
                            // no response needed in this test
                        }

                        @Override
                        public void onClose(MidiWebSocketSession session) {
                        }

                        @Override
                        public void onError(MidiWebSocketSession session, Throwable error) {
                        }
                    });
            try {
                assertTrue(opened.await(5, TimeUnit.SECONDS));
                await(() -> receivedMpmMessages.stream()
                        .anyMatch(QuerySessionNetworkMessage.class::isInstance), 3000);
                assertThat(receivedMpmMessages).anyMatch(QuerySessionNetworkMessage.class::isInstance);

                // The tunnel still works on the same physical WebSocket after the MPM exchange.
                byte[] afterMpm = "still-alive".getBytes(StandardCharsets.UTF_8);
                sendSlipPacket(simTcp, afterMpm);
                assertThat(readSlipPacket(simTcp)).isEqualTo(afterMpm);
            } finally {
                mpmClient.close();
            }
        } finally {
            tunnelClient.stop();
        }
    }

    @Test
    void replacesLocalSonoBusConnectionOnTheSameWebSocket() throws Exception {
        int basePort = TunnelTestPorts.freeTcpUdpPortRange(3);
        ClientSettings settings = clientSettings(basePort, basePort + 1, PASSWORD);
        SonoBusTunnelClientService tunnelClient = startClient(settings);
        try {
            try (Socket first = new Socket("127.0.0.1", basePort)) {
                first.setSoTimeout(5000);
                sendSlipPacket(first, "first".getBytes(StandardCharsets.UTF_8));
                assertThat(readSlipPacket(first)).isEqualTo("first".getBytes(StandardCharsets.UTF_8));
            }
            await(() -> tunnelServer.getLastError() == null, 100);
            try (Socket second = new Socket("127.0.0.1", basePort)) {
                second.setSoTimeout(5000);
                sendSlipPacket(second, "second".getBytes(StandardCharsets.UTF_8));
                assertThat(readSlipPacket(second)).isEqualTo("second".getBytes(StandardCharsets.UTF_8));
            }
        } finally {
            tunnelClient.stop();
        }
    }

    @Test
    void aNewLocalConnectionReplacesAnOpenOneOnTheSameWebSocket() throws Exception {
        int basePort = TunnelTestPorts.freeTcpUdpPortRange(3);
        ClientSettings settings = clientSettings(basePort, basePort + 1, PASSWORD);
        SonoBusTunnelClientService tunnelClient = startClient(settings);
        try (Socket first = new Socket("127.0.0.1", basePort)) {
            first.setSoTimeout(5000);
            sendSlipPacket(first, "first".getBytes(StandardCharsets.UTF_8));
            assertThat(readSlipPacket(first)).isEqualTo("first".getBytes(StandardCharsets.UTF_8));

            // The second SonoBus connection replaces the first one while it is still open.
            try (Socket second = new Socket("127.0.0.1", basePort)) {
                second.setSoTimeout(5000);
                sendSlipPacket(second, "second".getBytes(StandardCharsets.UTF_8));
                assertThat(readSlipPacket(second)).isEqualTo("second".getBytes(StandardCharsets.UTF_8));

                // The first local connection is closed by the tunnel client.
                assertThat(first.getInputStream()
                        .read()).isEqualTo(-1);
            }
        } finally {
            tunnelClient.stop();
        }
    }

    @Test
    void clientHeartbeatKeepsAnIdleTunnelAlive() throws Exception {
        tunnelServer.setHeartbeatTimings(600, 50);
        int basePort = TunnelTestPorts.freeTcpUdpPortRange(3);
        ClientSettings settings = clientSettings(basePort, basePort + 1, PASSWORD);
        SonoBusTunnelClientService tunnelClient = startClient(settings, 100, 50);
        try (Socket simTcp = new Socket("127.0.0.1", basePort)) {
            simTcp.setSoTimeout(5000);
            sendSlipPacket(simTcp, "first".getBytes(StandardCharsets.UTF_8));
            assertThat(readSlipPacket(simTcp)).isEqualTo("first".getBytes(StandardCharsets.UTF_8));
            assertThat(target.activeConnections()).isEqualTo(1);

            // Stay idle longer than the server heartbeat timeout: the client PING must keep the
            // tunnel alive.
            Thread.sleep(1500);
            assertThat(target.activeConnections()).isEqualTo(1);
            sendSlipPacket(simTcp, "still-alive".getBytes(StandardCharsets.UTF_8));
            assertThat(readSlipPacket(simTcp)).isEqualTo("still-alive".getBytes(StandardCharsets.UTF_8));
        } finally {
            tunnelClient.stop();
        }
    }

    @Test
    void serverHeartbeatTimeoutReleasesGhostSonoBusConnection() throws Exception {
        tunnelServer.setHeartbeatTimings(400, 50);
        int basePort = TunnelTestPorts.freeTcpUdpPortRange(3);
        ClientSettings settings = clientSettings(basePort, basePort + 1, PASSWORD);
        // Client heartbeat disabled: simulate a dead/half-open client that stops sending frames.
        SonoBusTunnelClientService tunnelClient = startClient(settings, 60_000, 1_000);
        try (Socket simTcp = new Socket("127.0.0.1", basePort)) {
            simTcp.setSoTimeout(5000);
            sendSlipPacket(simTcp, "first".getBytes(StandardCharsets.UTF_8));
            assertThat(readSlipPacket(simTcp)).isEqualTo("first".getBytes(StandardCharsets.UTF_8));
            assertThat(target.activeConnections()).isEqualTo(1);

            await(() -> target.activeConnections() == 0, 4000);
            assertThat(target.activeConnections()).isZero();
            await(() -> {
                try {
                    return simTcp.getInputStream()
                            .read() == -1;
                } catch (IOException e) {
                    return true;
                }
            }, 3000);
        } finally {
            tunnelClient.stop();
        }
    }

    @Test
    void rejectsTunnelWithWrongPassword() throws Exception {
        int basePort = TunnelTestPorts.freeTcpUdpPortRange(3);
        ClientSettings settings = clientSettings(basePort, basePort + 1, "wrong-password");
        SonoBusTunnelClientService tunnelClient = startClient(settings);
        try (Socket simTcp = new Socket("127.0.0.1", basePort)) {
            simTcp.setSoTimeout(4000);
            simTcp.getOutputStream().write("hello".getBytes(StandardCharsets.UTF_8));
            simTcp.getOutputStream().flush();
            // The server rejects the tunnel HELLO; the client closes the local SonoBus connection.
            assertEquals(-1, simTcp.getInputStream()
                    .read());
            await(() -> tunnelServer.getLastError() != null
                    && tunnelServer.getLastError()
                            .contains("authentication failed"), 3000);
            assertThat(tunnelServer.getLastError()).contains("authentication failed");
        } finally {
            tunnelClient.stop();
        }
    }

    private SonoBusTunnelClientService startClient(ClientSettings settings) {
        return startClient(settings, 10_000, 1_000);
    }

    private SonoBusTunnelClientService startClient(ClientSettings settings, long heartbeatIdleMs,
                                                   long heartbeatCheckMs) {
        SonoBusTunnelClientService client = new SonoBusTunnelClientService(codec, oscCodec,
                new SystemUdpSocketFactory(), context.getBean(MpmWebSocketHub.class));
        client.setHeartbeatTimings(heartbeatIdleMs, heartbeatCheckMs);
        client.start(settings);
        clients.add(client);
        return client;
    }

    private ClientSettings clientSettings(int localPort, int peerPort, String password) {
        ClientSettings settings = new ClientSettings();
        settings.setMpmHost("127.0.0.1");
        settings.setMpmPort(10192);
        settings.setTransport(RemoteTransportMode.WEBSOCKET);
        settings.setWebSocketHost("");
        settings.setWebSocketPort(wsPort);
        settings.setWebSocketPath("/mpm");
        settings.setWebSocketTls(false);
        settings.setSessionName(SESSION);
        settings.setPassword(password);
        settings.setSonoBusServerMode(SonoBusServerMode.PRIVATE);
        settings.setSonoBusTunnelLocalPort(localPort);
        settings.setSonoBusTunnelPeerPort(peerPort);
        settings.setSonoBusTunnelMaxPeerPorts(4);
        settings.setSonoBusTunnelAdvertiseHost("127.0.0.1");
        return settings;
    }

    private static byte[] sendSlipPacket(Socket socket, byte[] payload) throws IOException {
        byte[] encoded = com.hypercube.mpm.sonobus.tunnel.protocol.SlipCodec.encode(payload);
        socket.getOutputStream()
                .write(encoded);
        socket.getOutputStream()
                .flush();
        return encoded;
    }

    private static byte[] readSlipPacket(Socket socket) throws IOException {
        InputStream in = socket.getInputStream();
        ByteArrayOutputStream raw = new ByteArrayOutputStream();
        byte[] buffer = new byte[8192];
        while (true) {
            int read = in.read(buffer);
            if (read == -1) {
                throw new IOException("EOF before complete SLIP packet");
            }
            raw.write(buffer, 0, read);
            byte[] decoded = com.hypercube.mpm.sonobus.tunnel.protocol.SlipCodec.decode(raw.toByteArray());
            if (decoded != null) {
                return decoded;
            }
        }
    }

    private static byte[] readExactly(InputStream in, int length) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream(length);
        byte[] buffer = new byte[Math.min(length, 8192)];
        while (out.size() < length) {
            int read = in.read(buffer, 0, Math.min(buffer.length, length - out.size()));
            if (read == -1) {
                throw new IOException("EOF after " + out.size() + " of " + length + " bytes");
            }
            out.write(buffer, 0, read);
        }
        return out.toByteArray();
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

    /**
     * Minimal SonoBus target: TCP echo and UDP echo on the same port.
     */
    private static final class FakeEchoTarget implements AutoCloseable {
        private final ServerSocket tcp;
        private final DatagramSocket udp;
        private final AtomicInteger activeConnections = new AtomicInteger();

        private FakeEchoTarget(ServerSocket tcp, DatagramSocket udp) {
            this.tcp = tcp;
            this.udp = udp;
        }

        int activeConnections() {
            return activeConnections.get();
        }

        static FakeEchoTarget start() throws IOException {
            InetAddress loopback = InetAddress.getLoopbackAddress();
            ServerSocket tcp = null;
            DatagramSocket udp = null;
            for (int attempt = 0; attempt < 100 && udp == null; attempt++) {
                tcp = new ServerSocket(0, 16, loopback);
                try {
                    udp = new DatagramSocket(tcp.getLocalPort(), loopback);
                } catch (SocketException e) {
                    tcp.close();
                    tcp = null;
                }
            }
            if (tcp == null || udp == null) {
                throw new IllegalStateException("Cannot allocate fake SonoBus target");
            }
            FakeEchoTarget target = new FakeEchoTarget(tcp, udp);
            target.startThreads();
            return target;
        }

        int port() {
            return tcp.getLocalPort();
        }

        private void startThreads() {
            Thread.ofVirtual().name("fake-sonobus-tcp").start(() -> {
                while (!tcp.isClosed()) {
                    try {
                        Socket socket = tcp.accept();
                        activeConnections.incrementAndGet();
                        Thread.ofVirtual().name("fake-sonobus-tcp-conn").start(() -> {
                            try (socket) {
                                InputStream in = socket.getInputStream();
                                byte[] buffer = new byte[8192];
                                int read;
                                while ((read = in.read(buffer)) != -1) {
                                    socket.getOutputStream()
                                            .write(buffer, 0, read);
                                    socket.getOutputStream()
                                            .flush();
                                }
                            } catch (IOException ignored) {
                                // connection closed
                            } finally {
                                activeConnections.decrementAndGet();
                            }
                        });
                    } catch (IOException e) {
                        return;
                    }
                }
            });
            Thread.ofVirtual().name("fake-sonobus-udp").start(() -> {
                byte[] buffer = new byte[65535];
                while (!udp.isClosed()) {
                    try {
                        DatagramPacket packet = new DatagramPacket(buffer, buffer.length);
                        udp.receive(packet);
                        udp.send(new DatagramPacket(packet.getData(), packet.getLength(), packet.getSocketAddress()));
                    } catch (IOException e) {
                        return;
                    }
                }
            });
        }

        @Override
        public void close() {
            try {
                tcp.close();
            } catch (IOException ignored) {
                // best effort
            }
            udp.close();
        }
    }
}
