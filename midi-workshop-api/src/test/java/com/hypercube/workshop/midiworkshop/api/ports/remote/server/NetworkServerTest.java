package com.hypercube.workshop.midiworkshop.api.ports.remote.server;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NetworkServerTest {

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
