package com.hypercube.workshop.midiworkshop.api.ports.remote.client;

import com.hypercube.workshop.midiworkshop.api.errors.MidiConfigError;
import com.hypercube.workshop.midiworkshop.api.ports.remote.msg.MidiNetworkMessage;
import com.hypercube.workshop.midiworkshop.api.ports.remote.msg.NetWorkMessageOrigin;
import com.hypercube.workshop.midiworkshop.api.ports.remote.msg.NetworkMessage;
import com.hypercube.workshop.midiworkshop.api.ports.remote.msg.OpenSesssionNetworkMessage;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import javax.sound.midi.ShortMessage;
import java.io.Closeable;
import java.io.IOException;
import java.io.InputStream;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.BooleanSupplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NetworkMidiOutPortReconnectTest {
    private static final String DEVICE_NAME = "Mock-Synth";
    private static final String PASSWORD = "secret";

    @BeforeEach
    void setUp() {
        NetworkClientCredentials.clear();
    }

    @AfterEach
    void tearDown() {
        NetworkClientCredentials.clear();
    }

    @Test
    void reconnectsAndRestartsPacketIdsWhenTheServerRestarts() throws Exception {
        try (RestartableMockServer server = new RestartableMockServer(PASSWORD)) {
            server.start();
            NetworkMidiOutPort out = new NetworkMidiOutPort(server.definition(DEVICE_NAME), PASSWORD);
            CountDownLatch firstEcho = new CountDownLatch(1);
            CountDownLatch secondEcho = new CountDownLatch(1);
            AtomicInteger echoed = new AtomicInteger();
            out.open();
            out.getNetworkMidiInPort()
                    .addListener((device, event) -> {
                        if (echoed.incrementAndGet() == 1) {
                            firstEcho.countDown();
                        } else {
                            secondEcho.countDown();
                        }
                    });
            try {
                out.send(new ShortMessage(ShortMessage.NOTE_ON, 0, 60, 100), -1);
                assertTrue(server.awaitSessionCount(1, 2), "the first session should be opened");
                assertTrue(server.awaitMidiCount(1, 2), "the first MIDI message should be received");
                assertEquals(0L, server.packetIds()
                        .getFirst());
                assertTrue(firstEcho.await(2, TimeUnit.SECONDS), "the first MIDI message should be echoed");

                server.stop();
                // Let at least one failed reconnection attempt happen while the server is down.
                Thread.sleep(700);
                server.start();

                assertTrue(server.awaitSessionCount(2, 5), "the client should reconnect after server restart");
                out.send(new ShortMessage(ShortMessage.NOTE_ON, 0, 62, 100), -1);
                assertTrue(server.awaitMidiCount(2, 2), "the client should send MIDI after reconnecting");
                assertEquals(0L, server.packetIds()
                        .get(1), "a new session must start again from packet id 0");
                assertTrue(secondEcho.await(2, TimeUnit.SECONDS), "the network input listener should survive reconnection");
            } finally {
                out.close();
            }
        }
    }

    /**
     * Minimal TCP server that can stop and start again on the same port, like NetworkServer.
     */
    private static final class RestartableMockServer implements Closeable {
        private final int port;
        private final String expectedPassword;
        private final List<Long> packetIds = new CopyOnWriteArrayList<>();
        private final Object monitor = new Object();
        private volatile ServerSocket serverSocket;
        private volatile Socket activeClient;
        private volatile int sessionCount;
        private volatile int midiCount;

        private RestartableMockServer(String expectedPassword) throws IOException {
            this.expectedPassword = expectedPassword;
            try (ServerSocket probe = new ServerSocket(0)) {
                this.port = probe.getLocalPort();
            }
        }

        private String definition(String deviceName) {
            return NetworkMidiOutPort.remoteDefinition("127.0.0.1", port, deviceName);
        }

        private synchronized void start() throws IOException {
            if (serverSocket != null && !serverSocket.isClosed()) {
                return;
            }
            ServerSocket socket = new ServerSocket();
            socket.setReuseAddress(true);
            socket.bind(new InetSocketAddress("127.0.0.1", port));
            serverSocket = socket;
            Thread thread = new Thread(() -> acceptLoop(socket), "restartable-mock-server");
            thread.setDaemon(true);
            thread.start();
        }

        private synchronized void stop() throws IOException {
            ServerSocket socket = serverSocket;
            serverSocket = null;
            if (socket != null) {
                socket.close();
            }
            Socket client = activeClient;
            activeClient = null;
            if (client != null) {
                client.close();
            }
        }

        private void acceptLoop(ServerSocket socket) {
            try {
                while (!socket.isClosed()) {
                    Socket client = socket.accept();
                    activeClient = client;
                    handleClient(client);
                }
            } catch (IOException ignored) {
                // The server was stopped or restarted.
            }
        }

        private void handleClient(Socket client) {
            try (client) {
                InputStream in = client.getInputStream();
                for (; ; ) {
                    NetworkMessage msg = NetworkMessage.deserialize(NetWorkMessageOrigin.TCP, in);
                    if (msg instanceof OpenSesssionNetworkMessage open) {
                        if (!expectedPassword.equals(open.getPassword())) {
                            return;
                        }
                        synchronized (monitor) {
                            sessionCount++;
                            monitor.notifyAll();
                        }
                    } else if (msg instanceof MidiNetworkMessage midi) {
                        packetIds.add(midi.getSequence());
                        synchronized (monitor) {
                            midiCount++;
                            monitor.notifyAll();
                        }
                        new MidiNetworkMessage(NetWorkMessageOrigin.TCP, midi.getNetworkId(), midi.getTimestampTicks(),
                                midi.getSequence() + 1, midi.getEvent())
                                .serialize(client.getOutputStream());
                    }
                }
            } catch (IOException | MidiConfigError ignored) {
                // Connection closed by the client or by stop().
            }
        }

        private boolean awaitSessionCount(int expected, int timeoutSeconds) throws InterruptedException {
            return await(() -> sessionCount >= expected, timeoutSeconds);
        }

        private boolean awaitMidiCount(int expected, int timeoutSeconds) throws InterruptedException {
            return await(() -> midiCount >= expected, timeoutSeconds);
        }

        private boolean await(BooleanSupplier condition, int timeoutSeconds) throws InterruptedException {
            long deadline = System.currentTimeMillis() + timeoutSeconds * 1000L;
            synchronized (monitor) {
                while (!condition.getAsBoolean()) {
                    long remaining = deadline - System.currentTimeMillis();
                    if (remaining <= 0) {
                        return false;
                    }
                    monitor.wait(remaining);
                }
            }
            return true;
        }

        private List<Long> packetIds() {
            return packetIds;
        }

        @Override
        public void close() throws IOException {
            stop();
        }
    }
}
