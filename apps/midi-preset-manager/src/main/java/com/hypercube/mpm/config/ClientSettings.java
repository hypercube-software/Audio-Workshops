package com.hypercube.mpm.config;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.hypercube.workshop.midiworkshop.api.ports.remote.client.transport.RemoteTransportMode;
import lombok.Getter;
import lombok.Setter;

/**
 * Client-side remote access settings. A client only needs the MPM server host and port, the
 * session name and the session password. The SonoBus UDP port and connection server are
 * derived from them.
 */
@Getter
@Setter
public class ClientSettings extends SonoBusLaunchSettings {
    /**
     * Host name or IP address of the MPM server to query for the remote synthesizer list.
     */
    private String mpmHost = "";
    /**
     * TCP and UDP port of the MPM MIDI network server.
     */
    private int mpmPort = 10192;
    /**
     * Remote MIDI transport: DIRECT keeps the historical TCP+UDP sockets, WEBSOCKET uses a single
     * reliable WebSocket connection per MPM server (for example through Cloudflare Tunnel).
     */
    private RemoteTransportMode transport = RemoteTransportMode.DIRECT;
    /**
     * Optional public host name used in WEBSOCKET mode (for example the Cloudflare Tunnel
     * hostname). Empty means the same host as {@link #mpmHost}.
     */
    private String webSocketHost = "";
    /**
     * Public port used in WEBSOCKET mode (443 for Cloudflare over HTTPS, 80 for plain HTTP).
     */
    private int webSocketPort = 443;
    /**
     * WebSocket endpoint path on the public host in WEBSOCKET mode.
     */
    private String webSocketPath = "/mpm";
    /**
     * True to use wss:// (Cloudflare public hostname), false for ws:// (local test).
     */
    private boolean webSocketTls = true;
    /**
     * How SonoBus is used on the client: the standalone application launched by MPM, or the
     * SonoBus plug-in running in the user's DAW.
     */
    private SonoBusClientMode sonoBusMode = SonoBusClientMode.STANDALONE;
    /**
     * Runtime-only SonoBus connection server endpoint sent by the MPM server during session
     * discovery. Never persisted; empty means the historical derivation from {@link #mpmHost}.
     */
    @JsonIgnore
    private String sonoBusServerOverride = "";

    public ClientSettings() {
        setSonoBusUsername("MPM Client");
    }

    @Override
    public boolean isClientMode() {
        return true;
    }

    @Override
    @JsonIgnore
    public String getSonoBusServer() {
        if (getSonoBusServerMode() == SonoBusServerMode.PUBLIC) {
            return PUBLIC_SONOBUS_SERVER;
        }
        if (sonoBusServerOverride != null && !sonoBusServerOverride.isBlank()) {
            return sonoBusServerOverride.trim();
        }
        return formatServer(mpmHost, PRIVATE_SONOBUS_PORT);
    }

    /**
     * Resolve the SonoBus connection server actually passed to SonoBus.
     */
    public String resolveSonoBusServer() {
        return getSonoBusServer();
    }

    public ClientSettings copy() {
        ClientSettings copy = new ClientSettings();
        copySonoBusFieldsTo(copy);
        copy.mpmHost = mpmHost;
        copy.mpmPort = mpmPort;
        copy.transport = transport;
        copy.webSocketHost = webSocketHost;
        copy.webSocketPort = webSocketPort;
        copy.webSocketPath = webSocketPath;
        copy.webSocketTls = webSocketTls;
        copy.sonoBusMode = sonoBusMode;
        copy.sonoBusServerOverride = sonoBusServerOverride;
        return copy;
    }
}
