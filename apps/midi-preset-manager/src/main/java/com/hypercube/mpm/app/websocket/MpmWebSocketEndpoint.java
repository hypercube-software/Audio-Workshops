package com.hypercube.mpm.app.websocket;

import com.hypercube.mpm.config.ClientSettings;

import java.net.URI;

/**
 * Resolves the public MPM WebSocket endpoint from the client settings.
 */
public final class MpmWebSocketEndpoint {
    private MpmWebSocketEndpoint() {
    }

    public static URI from(ClientSettings settings) {
        String configuredHost = settings.getWebSocketHost();
        String host = (configuredHost != null && !configuredHost.isBlank() ? configuredHost : settings.getMpmHost()).trim();
        int port = settings.getWebSocketPort();
        String path = settings.getWebSocketPath();
        if (path == null || path.isBlank()) {
            path = "/mpm";
        } else if (!path.startsWith("/")) {
            path = "/" + path;
        }
        String scheme = settings.isWebSocketTls() ? "wss" : "ws";
        String hostPart = host.contains(":") && !host.startsWith("[") ? "[" + host + "]" : host;
        return URI.create("%s://%s:%d%s".formatted(scheme, hostPart, port, path));
    }
}
