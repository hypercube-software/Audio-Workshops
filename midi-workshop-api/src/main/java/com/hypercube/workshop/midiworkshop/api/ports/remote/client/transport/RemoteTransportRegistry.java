package com.hypercube.workshop.midiworkshop.api.ports.remote.client.transport;

import com.hypercube.workshop.midiworkshop.api.errors.RemoteDeviceError;
import com.hypercube.workshop.midiworkshop.api.ports.remote.websocket.MidiWebSocketClientFactory;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;

import java.net.URI;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Application-wide configuration and transport cache for remote MIDI clients.
 * <p>The remote MIDI port definitions keep their historical {@code host:port:deviceName} shape.
 * The transport mode decides how {@code host:port} is reached: raw TCP+UDP sockets in
 * {@link RemoteTransportMode#DIRECT}, or {@code wss://host:port<path>} in
 * {@link RemoteTransportMode#WEBSOCKET}. The host and port are the public Cloudflare hostname and
 * port (usually 443) in WebSocket mode.</p>
 */
@Slf4j
public class RemoteTransportRegistry {
    private static final Map<String, MidiTransport> transports = new ConcurrentHashMap<>();
    @Getter
    private static volatile RemoteTransportMode mode = RemoteTransportMode.DIRECT;
    @Getter
    private static volatile MidiWebSocketClientFactory webSocketClientFactory;
    @Getter
    private static volatile String webSocketPath = "/mpm";
    @Getter
    private static volatile boolean webSocketTls = true;

    private RemoteTransportRegistry() {
    }

    /**
     * Select the client transport and the WebSocket client adapter. Closes and forgets cached
     * transports from the previous configuration.
     */
    public static synchronized void configure(RemoteTransportMode transportMode,
                                              MidiWebSocketClientFactory clientFactory,
                                              String path,
                                              boolean tls) {
        reset();
        mode = transportMode == null ? RemoteTransportMode.DIRECT : transportMode;
        webSocketClientFactory = clientFactory;
        webSocketPath = path == null || path.isBlank() ? "/mpm" : path;
        webSocketTls = tls;
    }

    /**
     * Close every cached transport and return to the default direct mode. Primarily used by
     * tests and application shutdown.
     */
    public static synchronized void reset() {
        transports.values()
                .forEach(transport -> {
                    try {
                        transport.close();
                    } catch (RuntimeException e) {
                        log.debug("Error closing remote transport", e);
                    }
                });
        transports.clear();
        mode = RemoteTransportMode.DIRECT;
        webSocketClientFactory = null;
        webSocketPath = "/mpm";
        webSocketTls = true;
    }

    public static MidiSession openSession(String host, int port, SessionParameters parameters, MidiSessionListener listener) {
        MidiTransport transport = transportFor(host, port);
        return transport.openSession(parameters, listener);
    }

    private static MidiTransport transportFor(String host, int port) {
        RemoteTransportMode currentMode = mode;
        String key = currentMode + "|" + host + "|" + port + "|" + webSocketPath + "|" + webSocketTls;
        return transports.computeIfAbsent(key, ignored -> {
            if (currentMode == RemoteTransportMode.WEBSOCKET) {
                MidiWebSocketClientFactory factory = webSocketClientFactory;
                if (factory == null) {
                    throw new RemoteDeviceError("No WebSocket client adapter is configured for MPM over HTTP", null);
                }
                return new WebSocketTransport(host, port, factory, webSocketPath, webSocketTls);
            }
            return new RawTransport(host, port);
        });
    }

    public static URI webSocketUri(String host, int port) {
        return new WebSocketTransport(host, port, webSocketClientFactory, webSocketPath, webSocketTls)
                .endpointUri();
    }
}
