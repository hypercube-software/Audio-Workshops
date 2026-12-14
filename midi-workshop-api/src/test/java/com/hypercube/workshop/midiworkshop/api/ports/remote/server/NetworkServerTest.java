package com.hypercube.workshop.midiworkshop.api.ports.remote.server;

import com.hypercube.workshop.midiworkshop.api.errors.MidiError;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.ServerSocket;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NetworkServerTest {

    @Test
    void serverCanStartStopAndRestart() throws IOException {
        int port;
        try (ServerSocket probe = new ServerSocket(0)) {
            port = probe.getLocalPort();
        }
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
}
