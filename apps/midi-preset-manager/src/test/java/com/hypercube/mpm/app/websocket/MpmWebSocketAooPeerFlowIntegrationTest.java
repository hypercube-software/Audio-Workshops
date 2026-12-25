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
import com.hypercube.mpm.sonobus.tunnel.protocol.PeerJoinMessage;
import com.hypercube.mpm.sonobus.tunnel.protocol.SlipCodec;
import com.hypercube.mpm.sonobus.tunnel.protocol.TunnelFrameCodec;
import com.hypercube.mpm.sonobus.tunnel.testsupport.TunnelTestPorts;
import com.hypercube.workshop.midiworkshop.api.ports.remote.client.transport.RemoteTransportMode;
import com.hypercube.workshop.midiworkshop.api.ports.remote.server.NetworkServer;
import com.hypercube.workshop.midiworkshop.api.ports.remote.server.NetworkServerConnection;
import com.hypercube.workshop.midiworkshop.api.ports.remote.server.WebSocketNetworkServer;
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
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * End-to-end validation of the AOO-aware part of the MPM SonoBus tunnel: the fake SonoBus
 * connection server announces a peer, the tunnel rewrites the peer address to its local relay
 * port, and peer datagrams (audio / chat / pings) travel through the shared WebSocket in both
 * directions without ever using the real peer address on the SonoBus-facing side.
 */
class MpmWebSocketAooPeerFlowIntegrationTest {
    private static final String PASSWORD = "secret";
    private static final String SESSION = "phonic-garden";
    private static final String GROUP = "demo-group";
    private static final String PEER_USER = "bob";
    private static final long TOKEN = 123456789L;

    private final TunnelFrameCodec codec = new TunnelFrameCodec();
    private final OscAooCodec oscCodec = new OscAooCodec();

    private AnnotationConfigApplicationContext context;
    private RemoteControlApiService api;
    private WebSocketNetworkServer wsServer;
    private SonoBusTunnelServerService tunnelServer;
    private SonoBusTunnelClientService tunnelClient;
    private FakeAooServer target;
    private DatagramSocket realPeerSocket;
    private int wsPort;

    @BeforeEach
    void setUp() throws Exception {
        realPeerSocket = new DatagramSocket(0, InetAddress.getLoopbackAddress());
        realPeerSocket.setSoTimeout(4000);
        target = FakeAooServer.start(realPeerSocket.getLocalPort());

        NetworkServer networkServer = mock(NetworkServer.class);
        when(networkServer.isListening()).thenReturn(true);
        when(networkServer.openConnection(any())).thenReturn(new NetworkServerConnection() {
            @Override
            public void receive(com.hypercube.workshop.midiworkshop.api.ports.remote.msg.NetworkMessage message) {
                // MPM protocol messages are not exercised by this test
            }

            @Override
            public void closed() {
                // nothing to release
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

        int basePort = TunnelTestPorts.freeTcpUdpPortRange(2);
        ClientSettings settings = new ClientSettings();
        settings.setMpmHost("127.0.0.1");
        settings.setTransport(RemoteTransportMode.WEBSOCKET);
        settings.setWebSocketPort(wsPort);
        settings.setWebSocketPath("/mpm");
        settings.setWebSocketTls(false);
        settings.setSessionName(SESSION);
        settings.setPassword(PASSWORD);
        settings.setSonoBusServerMode(SonoBusServerMode.PRIVATE);
        settings.setSonoBusTunnelLocalPort(basePort);
        settings.setSonoBusTunnelPeerPort(basePort + 1);
        settings.setSonoBusTunnelMaxPeerPorts(4);
        settings.setSonoBusTunnelAdvertiseHost("127.0.0.1");
        tunnelClient = new SonoBusTunnelClientService(codec, oscCodec, new SystemUdpSocketFactory(),
                context.getBean(MpmWebSocketHub.class));
        tunnelClient.start(settings);
        this.basePort = basePort;
    }

    private int basePort;

    @AfterEach
    void tearDown() {
        if (tunnelClient != null) {
            tunnelClient.stop();
        }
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
        if (realPeerSocket != null) {
            realPeerSocket.close();
        }
    }

    @Test
    void rewritesPeerJoinAndRelaysPeerDatagramsThroughSharedWebSocket() throws Exception {
        try (Socket simTcp = new Socket("127.0.0.1", basePort);
             DatagramSocket simUdp = new DatagramSocket(0, InetAddress.getLoopbackAddress())) {
            simTcp.setSoTimeout(4000);
            simTcp.setTcpNoDelay(true);
            simUdp.setSoTimeout(4000);

            // 1. The AOO server peer announcement is rewritten to the local peer relay port.
            PeerJoinMessage rewritten = readPeerJoin(simTcp.getInputStream());
            assertThat(rewritten.getGroup()).isEqualTo(GROUP);
            assertThat(rewritten.getUser()).isEqualTo(PEER_USER);
            assertThat(rewritten.getToken()).isEqualTo(TOKEN);
            assertThat(rewritten.getPublicHost()).isEqualTo("127.0.0.1");
            assertThat(rewritten.getLocalHost()).isEqualTo("127.0.0.1");
            assertThat(rewritten.getPublicPort()).isEqualTo(basePort + 1);
            assertThat(rewritten.getLocalPort()).isEqualTo(basePort + 1);

            // 2. UDP control traffic to the connection server still goes through the tunnel.
            InetSocketAddress tunnelServerAddress = new InetSocketAddress("127.0.0.1", basePort);
            sendAndReceive(simUdp, tunnelServerAddress, "request".getBytes(StandardCharsets.UTF_8), tunnelServerAddress);

            // 3. Peer datagrams sent to the relay port reach the real peer through the tunnel.
            InetSocketAddress tunnelPeer = new InetSocketAddress("127.0.0.1", basePort + 1);
            byte[] chat = "hello from SonoBus client".getBytes(StandardCharsets.UTF_8);
            simUdp.send(new DatagramPacket(chat, chat.length, tunnelPeer));

            DatagramPacket atPeer = new DatagramPacket(new byte[65535], 65535);
            realPeerSocket.receive(atPeer);
            assertThat(Arrays.copyOf(atPeer.getData(), atPeer.getLength())).isEqualTo(chat);
            InetSocketAddress remoteRelayAddress = (InetSocketAddress) atPeer.getSocketAddress();
            // Sent by the tunnel server, not by the SonoBus-facing tunnel client.
            assertThat(remoteRelayAddress.getPort()).isNotEqualTo(basePort + 1);

            // 4. Peer datagrams coming from the real peer are delivered to SonoBus on the relay port.
            byte[] hostAudio = "audio/chat from SonoBus host".getBytes(StandardCharsets.UTF_8);
            realPeerSocket.send(new DatagramPacket(hostAudio, hostAudio.length, remoteRelayAddress));

            DatagramPacket atClient = new DatagramPacket(new byte[65535], 65535);
            simUdp.receive(atClient);
            assertThat(Arrays.copyOf(atClient.getData(), atClient.getLength())).isEqualTo(hostAudio);
            assertThat(atClient.getAddress()).isEqualTo(InetAddress.getLoopbackAddress());
            assertThat(atClient.getPort()).isEqualTo(basePort + 1);
        }
    }

    private static void sendAndReceive(DatagramSocket socket, InetSocketAddress destination,
                                       byte[] payload, InetSocketAddress expectedSource) throws IOException {
        socket.send(new DatagramPacket(payload, payload.length, destination));
        DatagramPacket response = new DatagramPacket(new byte[65535], 65535);
        socket.receive(response);
        assertThat(Arrays.copyOf(response.getData(), response.getLength())).isEqualTo(payload);
        assertThat(new InetSocketAddress(response.getAddress(), response.getPort())).isEqualTo(expectedSource);
    }

    private static PeerJoinMessage readPeerJoin(InputStream in) throws IOException {
        OscAooCodec codec = new OscAooCodec();
        ByteArrayOutputStream accumulated = new ByteArrayOutputStream();
        byte[] buffer = new byte[4096];
        int read;
        while ((read = in.read(buffer)) != -1) {
            accumulated.write(buffer, 0, read);
            byte[] decoded = SlipCodec.decode(accumulated.toByteArray());
            if (decoded != null) {
                var join = codec.parsePeerJoin(decoded);
                if (join.isPresent()) {
                    return join.get();
                }
            }
        }
        throw new AssertionError("Tunnel closed before sending a rewritten PEER_JOIN");
    }

    /**
     * Fake SonoBus host: its TCP side sends an AOO PEER_JOIN announcing the real peer UDP
     * socket, its UDP side echoes datagrams (connection server handshake).
     */
    private static final class FakeAooServer implements AutoCloseable {
        private final ServerSocket tcpServer;
        private final DatagramSocket udpServer;
        private final PeerJoinMessage peerJoin;

        private FakeAooServer(ServerSocket tcpServer, DatagramSocket udpServer, PeerJoinMessage peerJoin) {
            this.tcpServer = tcpServer;
            this.udpServer = udpServer;
            this.peerJoin = peerJoin;
        }

        static FakeAooServer start(int realPeerPort) throws IOException {
            InetAddress loopback = InetAddress.getLoopbackAddress();
            ServerSocket tcp = null;
            DatagramSocket udp = null;
            for (int attempt = 0; attempt < 50 && udp == null; attempt++) {
                tcp = new ServerSocket(0, 16, loopback);
                try {
                    udp = new DatagramSocket(tcp.getLocalPort(), loopback);
                } catch (SocketException e) {
                    tcp.close();
                    tcp = null;
                }
            }
            if (tcp == null || udp == null) {
                throw new IllegalStateException("Cannot allocate TCP+UDP fake AOO server");
            }
            PeerJoinMessage join = new PeerJoinMessage(GROUP, PEER_USER,
                    "127.0.0.1", realPeerPort, "127.0.0.1", realPeerPort, TOKEN);
            FakeAooServer server = new FakeAooServer(tcp, udp, join);
            server.startThreads();
            return server;
        }

        int port() {
            return tcpServer.getLocalPort();
        }

        private void startThreads() {
            OscAooCodec codec = new OscAooCodec();
            Thread.ofVirtual().name("fake-aoo-tcp-accept").start(() -> {
                while (!tcpServer.isClosed()) {
                    try {
                        Socket socket = tcpServer.accept();
                        Thread.ofVirtual().name("fake-aoo-tcp-conn").start(() -> {
                            try (socket) {
                                byte[] packet = SlipCodec.encode(codec.encodePeerJoin(peerJoin));
                                socket.getOutputStream().write(packet);
                                socket.getOutputStream().flush();
                                while (socket.getInputStream().read() != -1) {
                                    // keep the control connection open
                                }
                            } catch (IOException ignored) {
                                // connection closed
                            }
                        });
                    } catch (IOException e) {
                        return;
                    }
                }
            });
            Thread.ofVirtual().name("fake-aoo-udp").start(() -> {
                byte[] buffer = new byte[65535];
                while (!udpServer.isClosed()) {
                    try {
                        DatagramPacket packet = new DatagramPacket(buffer, buffer.length);
                        udpServer.receive(packet);
                        udpServer.send(new DatagramPacket(packet.getData(), packet.getLength(), packet.getSocketAddress()));
                    } catch (IOException e) {
                        return;
                    }
                }
            });
        }

        @Override
        public void close() {
            try {
                tcpServer.close();
            } catch (IOException ignored) {
                // best effort
            }
            udpServer.close();
        }
    }
}
