package com.hypercube.mpm.app;

import org.junit.jupiter.api.Test;

import java.net.ServerSocket;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class NetworkSessionQueryClientTest {
    @Test
    void reportsAClearMessageWhenNoServerIsListening() throws Exception {
        int port;
        try (ServerSocket probe = new ServerSocket(0)) {
            port = probe.getLocalPort();
        }
        NetworkSessionQueryClient client = new NetworkSessionQueryClient();

        RemoteSessionException error = assertThrows(RemoteSessionException.class,
                () -> client.query("127.0.0.1", port, "phonic-garden", "secret"));

        assertEquals("Server is not listening yet. Please retry later.", error.getMessage());
    }
}
