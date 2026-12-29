package com.hypercube.workshop.midiworkshop.api.ports.remote.server;

import com.hypercube.workshop.midiworkshop.api.errors.MidiError;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.DatagramSocket;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NetworkServerTest {

    /**
     * Find a port that can be bound for both UDP and TCP. Some Windows installations exclude
     * ranges of ephemeral ports for UDP, so choosing a TCP port first is not enough.
     */
    private static int freeTcpUdpPort() throws IOException {
        for (int attempt = 0; attempt < 20; attempt++) {
            try (DatagramSocket udp = new DatagramSocket(null)) {
                udp.setReuseAddress(true);
                udp.bind(new InetSocketAddress(0));
                int port = udp.getLocalPort();
                try (ServerSocket tcp = new ServerSocket()) {
                    tcp.setReuseAddress(true);
                    tcp.bind(new InetSocketAddress(port));
                    return port;
                }
            } catch (IOException e) {
                // Try another port.
            }
        }
        throw new IOException("No port available for both TCP and UDP");
    }

    @Test
    void serverCanStartStopAndRestart() throws IOException {
        int port = freeTcpUdpPort();
        NetworkServer server = new NetworkServer(new NetworkServerConfig(null, null), "");
        List<Boolean> states = new CopyOnWriteArrayList<>();
        server.addListeningListener(states::add);
        try {
            server.start(port);
            assertTrue(server.isListening());

            server.stop();
            assertFalse(server.isListening());

            server.start(port);
            assertTrue(server.isListening());
        } finally {
            server.stop();
        }
        assertFalse(server.isListening());
        assertEquals(List.of(false, true, false, true, false), states);
    }

    @Test
    void serverReportsBindFailure() throws IOException {
        int port;
        try (ServerSocket blocker = new ServerSocket(0)) {
            port = blocker.getLocalPort();
            NetworkServer server = new NetworkServer(new NetworkServerConfig(null, null), "");
            assertThrows(MidiError.class, () -> server.start(port));
            assertFalse(server.isListening());
        }
    }

    @Test
    void passwordChangeExpiresEverySession() {
        NetworkServer server = new NetworkServer(new NetworkServerConfig(null, null), "old");
        server.getSessions()
                .put(1L, new NetworkServerSession(null, 1L, null, 0));
        server.getSessions()
                .put(2L, new NetworkServerSession(null, 2L, null, 1));

        server.setPassword("new");

        assertTrue(server.getSessions()
                .isEmpty());
        assertTrue(server.isAuthenticationEnabled());
    }

    @Test
    void disablingAuthenticationStillExpiresSessions() {
        NetworkServer server = new NetworkServer(new NetworkServerConfig(null, null), "old");
        server.getSessions()
                .put(1L, new NetworkServerSession(null, 1L, null, 0));

        server.setPassword("");

        assertTrue(server.getSessions()
                .isEmpty());
        assertFalse(server.isAuthenticationEnabled());
    }

    @Test
    void expiringASessionNotifiesPlayoutDelayListeners() {
        NetworkServer server = new NetworkServer(new NetworkServerConfig(null, null), "old");
        List<Long> closedSessions = new CopyOnWriteArrayList<>();
        server.addPlayoutDelayListener(new PlayoutDelayListener() {
            @Override
            public void onPlayoutDelayMeasured(long networkId, long delayMs) {
                // No automatic probe is running in this test.
            }

            @Override
            public void onSessionClosed(long networkId) {
                closedSessions.add(networkId);
            }
        });
        server.getSessions()
                .put(7L, new NetworkServerSession(null, 7L, null, 0));

        server.setPassword("new");

        assertEquals(List.of(7L), closedSessions);
    }
}
