package com.hypercube.workshop.midiworkshop.api.ports.remote.client;

import com.hypercube.workshop.midiworkshop.api.ports.remote.msg.CloseSessionNetworkMessage;
import com.hypercube.workshop.midiworkshop.api.ports.remote.msg.NetWorkMessageOrigin;
import com.hypercube.workshop.midiworkshop.api.ports.remote.msg.NetworkMessage;
import com.hypercube.workshop.midiworkshop.api.ports.remote.msg.OpenSesssionNetworkMessage;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NetworkMidiOutPortGracefulCloseTest {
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
    void aServerCloseMessageStopsThePortWithoutReconnectingAndNotifiesListeners() throws Exception {
        AtomicInteger accepts = new AtomicInteger();
        try (ServerSocket server = new ServerSocket(0)) {
            Thread serverThread = new Thread(() -> serve(server, accepts), "graceful-close-server");
            serverThread.setDaemon(true);
            serverThread.start();

            String definition = NetworkMidiOutPort.remoteDefinition("127.0.0.1", server.getLocalPort(), DEVICE_NAME);
            AtomicReference<String> closedDefinition = new AtomicReference<>();
            CountDownLatch closed = new CountDownLatch(1);
            NetworkSessionCloseListener listener = closedDef -> {
                closedDefinition.set(closedDef);
                closed.countDown();
            };
            NetworkMidiOutPort.addGracefulCloseListener(listener);
            NetworkMidiOutPort out = new NetworkMidiOutPort(definition, PASSWORD);
            try {
                out.open();

                assertTrue(closed.await(2, TimeUnit.SECONDS), "the listener should be notified");
                assertEquals(definition, closedDefinition.get());
                assertFalse(out.isOpen(), "the port should be closed after a graceful server close");

                Thread.sleep(700);
                assertEquals(1, accepts.get(), "the client must not reconnect after a graceful close");
            } finally {
                NetworkMidiOutPort.removeGracefulCloseListener(listener);
                out.close();
            }
        }
    }

    private static void serve(ServerSocket server, AtomicInteger accepts) {
        try {
            while (!server.isClosed()) {
                try (Socket client = server.accept()) {
                    accepts.incrementAndGet();
                    InputStream in = client.getInputStream();
                    NetworkMessage first = NetworkMessage.deserialize(NetWorkMessageOrigin.TCP, in);
                    if (first instanceof OpenSesssionNetworkMessage open) {
                        new CloseSessionNetworkMessage(NetWorkMessageOrigin.TCP, open.getNetworkId())
                                .serialize(client.getOutputStream());
                        client.getOutputStream()
                                .flush();
                    }
                    // Drain until the client closes its side.
                    while (in.read() != -1) {
                        // ignore
                    }
                }
            }
        } catch (IOException ignored) {
            // Test cleanup closes the server socket.
        }
    }
}
