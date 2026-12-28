package com.hypercube.workshop.midiworkshop.api.ports.remote.client;

import com.hypercube.workshop.midiworkshop.api.ports.remote.msg.MidiNetworkMessage;
import com.hypercube.workshop.midiworkshop.api.ports.remote.msg.NetWorkMessageOrigin;
import com.hypercube.workshop.midiworkshop.api.ports.remote.msg.NetworkMessage;
import com.hypercube.workshop.midiworkshop.api.ports.remote.msg.NetworkMessageType;
import com.hypercube.workshop.midiworkshop.api.ports.remote.msg.OpenSesssionNetworkMessage;
import com.hypercube.workshop.midiworkshop.api.ports.remote.msg.SessionErrorNetworkMessage;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import javax.sound.midi.ShortMessage;
import java.io.Closeable;
import java.io.IOException;
import java.io.InputStream;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.Objects;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Test the network client against a mock server, so no MIDI hardware and no real
 * {@link com.hypercube.workshop.midiworkshop.api.ports.remote.server.NetworkServer} is needed.
 */
class NetworkMidiOutPortMockServerTest {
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
    void sendsTheBoundPasswordAndReceivesEchoedMidi() throws Exception {
        try (MockRemoteServer server = new MockRemoteServer(PASSWORD)) {
            String definition = server.definition(DEVICE_NAME);
            NetworkClientCredentials.setPassword(definition, PASSWORD);

            NetworkMidiOutPort out = new NetworkMidiOutPort(definition);
            CountDownLatch echoed = new CountDownLatch(1);
            out.open();
            assertNotNull(out.getNetworkMidiInPort());
            out.getNetworkMidiInPort()
                    .addListener((device, event) -> echoed.countDown());
            try {
                out.send(new ShortMessage(ShortMessage.NOTE_ON, 0, 60, 100), -1);

                assertTrue(server.awaitOpenSession(), "the server should receive the open session");
                assertEquals(PASSWORD, server.getReceivedPassword());
                assertTrue(server.awaitMidiMessage(), "the server should receive the MIDI message");
                assertEquals(0x90, server.getReceivedMidiStatus());
                assertTrue(echoed.await(2, TimeUnit.SECONDS), "the client should receive the echoed MIDI message");
            } finally {
                out.close();
            }
        }
    }

    @Test
    void aWrongPasswordIsRejectedAndClosesTheConnection() throws Exception {
        try (MockRemoteServer server = new MockRemoteServer(PASSWORD)) {
            String definition = server.definition(DEVICE_NAME);
            NetworkClientCredentials.setPassword(definition, "wrong");

            NetworkMidiOutPort out = new NetworkMidiOutPort(definition);
            out.open();
            assertTrue(server.awaitOpenSession());
            assertEquals("wrong", server.getReceivedPassword());
            assertTrue(server.awaitRejection(), "the server should reject the session");

            long deadline = System.currentTimeMillis() + 2000;
            while (out.isOpen() && System.currentTimeMillis() < deadline) {
                Thread.sleep(10);
            }
            assertFalse(out.isOpen(), "the client should close the connection after a session error");
        }
    }

    /**
     * Minimal TCP server speaking the same message format as NetworkServer.
     * <p>UDP is intentionally ignored: the client falls back to TCP for every message.</p>
     */
    private static final class MockRemoteServer implements Closeable {
        private final ServerSocket serverSocket;
        private final String expectedPassword;
        private final CountDownLatch openSession = new CountDownLatch(1);
        private final CountDownLatch midiMessage = new CountDownLatch(1);
        private final CountDownLatch rejection = new CountDownLatch(1);
        private volatile String receivedPassword;
        private volatile int receivedMidiStatus = -1;

        private MockRemoteServer(String expectedPassword) throws IOException {
            this.expectedPassword = expectedPassword;
            this.serverSocket = new ServerSocket(0);
            Thread thread = new Thread(this::serve, "mock-remote-server");
            thread.setDaemon(true);
            thread.start();
        }

        private String definition(String deviceName) {
            return NetworkMidiOutPort.remoteDefinition("127.0.0.1", serverSocket.getLocalPort(), deviceName);
        }

        private void serve() {
            try (Socket client = serverSocket.accept()) {
                InputStream in = client.getInputStream();
                NetworkMessage first = NetworkMessage.deserialize(NetWorkMessageOrigin.TCP, in);
                if (!(first instanceof OpenSesssionNetworkMessage open)) {
                    return;
                }
                receivedPassword = open.getPassword();
                openSession.countDown();
                if (!Objects.equals(expectedPassword, receivedPassword)) {
                    new SessionErrorNetworkMessage(NetWorkMessageOrigin.TCP, open.getNetworkId(),
                            NetworkMessageType.AUTHENTICATION_FAILED, "Invalid password")
                            .serialize(client.getOutputStream());
                    rejection.countDown();
                    return;
                }
                NetworkMessage second = NetworkMessage.deserialize(NetWorkMessageOrigin.TCP, in);
                if (second instanceof MidiNetworkMessage midi) {
                    receivedMidiStatus = midi.getEvent()
                            .getMessage()
                            .getStatus();
                    midiMessage.countDown();
                    new MidiNetworkMessage(NetWorkMessageOrigin.TCP, midi.getNetworkId(), midi.getTimestampTicks(),
                            midi.getSequence() + 1, midi.getEvent())
                            .serialize(client.getOutputStream());
                }
                // Keep the connection open until the client closes it.
                while (in.read() != -1) {
                    // ignore unexpected bytes
                }
            } catch (IOException e) {
                // The client closed the connection: this is the expected end of the test.
            }
        }

        private String getReceivedPassword() {
            return receivedPassword;
        }

        private int getReceivedMidiStatus() {
            return receivedMidiStatus;
        }

        private boolean awaitOpenSession() throws InterruptedException {
            return openSession.await(2, TimeUnit.SECONDS);
        }

        private boolean awaitMidiMessage() throws InterruptedException {
            return midiMessage.await(2, TimeUnit.SECONDS);
        }

        private boolean awaitRejection() throws InterruptedException {
            return rejection.await(2, TimeUnit.SECONDS);
        }

        @Override
        public void close() throws IOException {
            serverSocket.close();
        }
    }
}
