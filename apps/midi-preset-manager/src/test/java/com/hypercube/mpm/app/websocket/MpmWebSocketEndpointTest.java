package com.hypercube.mpm.app.websocket;

import com.hypercube.mpm.config.ClientSettings;
import org.junit.jupiter.api.Test;

import java.net.URI;

import static org.assertj.core.api.Assertions.assertThat;

class MpmWebSocketEndpointTest {
    @Test
    void buildsWssUriWithFallbackHostAndPathNormalization() {
        ClientSettings settings = new ClientSettings();
        settings.setMpmHost("mpm.phonic-garden.com");
        settings.setWebSocketHost("");
        settings.setWebSocketPort(443);
        settings.setWebSocketPath("mpm");
        settings.setWebSocketTls(true);

        assertThat(MpmWebSocketEndpoint.from(settings))
                .isEqualTo(URI.create("wss://mpm.phonic-garden.com:443/mpm"));
    }

    @Test
    void prefersExplicitWebSocketHostAndSupportsPlainWs() {
        ClientSettings settings = new ClientSettings();
        settings.setMpmHost("direct.example.com");
        settings.setWebSocketHost("tunnel.example.com");
        settings.setWebSocketPort(8080);
        settings.setWebSocketPath("/mpm");
        settings.setWebSocketTls(false);

        assertThat(MpmWebSocketEndpoint.from(settings))
                .isEqualTo(URI.create("ws://tunnel.example.com:8080/mpm"));
    }
}
