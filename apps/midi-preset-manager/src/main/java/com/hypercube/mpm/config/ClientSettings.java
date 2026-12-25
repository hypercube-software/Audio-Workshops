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
    public static final int DEFAULT_SONOBUS_TUNNEL_LOCAL_PORT = 12000;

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
     * Local TCP+UDP port listened to by the MPM SonoBus tunnel client. SonoBus (standalone or VST)
     * connects to {@code 127.0.0.1:<this port>} in WebSocket + PRIVATE mode.
     */
    private int sonoBusTunnelLocalPort = DEFAULT_SONOBUS_TUNNEL_LOCAL_PORT;
    /**
     * First local UDP relay port used to emulate AOO peers through the tunnel (one port per peer).
     */
    private int sonoBusTunnelPeerPort = 12001;
    /**
     * Number of local UDP relay ports available from {@link #sonoBusTunnelPeerPort}.
     */
    private int sonoBusTunnelMaxPeerPorts = 32;
    /**
     * Host advertised in the rewritten AOO {@code /aoo/client/peer/join} messages. SonoBus runs on
     * the same machine as the tunnel client, so loopback works.
     */
    private String sonoBusTunnelAdvertiseHost = "127.0.0.1";
    /**
     * Stable identifier of this MPM client installation, sent in the SonoBus tunnel HELLO so a
     * reconnection immediately evicts the previous tunnel session of the same client.
     */
    private String clientId = "";
    /**
     * Client-side receive jitter buffer profile (live vs recording), applied to the generated
     * SonoBus standalone setup and shown as a reminder for the VST plug-in.
     */
    private SonoBusJitterProfile sonoBusJitterProfile = SonoBusJitterProfile.LIVE;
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
        if (isSonoBusTunnelEnabled()) {
            return formatServer("127.0.0.1", getSonoBusTunnelLocalPort());
        }
        if (sonoBusServerOverride != null && !sonoBusServerOverride.isBlank()) {
            return sonoBusServerOverride.trim();
        }
        return formatServer(mpmHost, PRIVATE_SONOBUS_PORT);
    }

    /**
     * In tunnel mode the client SonoBus must not use the same local UDP port as the server
     * SonoBus (mpmPort + 2 on the server). When the server SonoBus receives a peer announce, the
     * client local address is {@code 127.0.0.1:<client UDP port>}; if that port were the server
     * SonoBus port, the server would select its own socket as the peer and send chat/audio to
     * itself instead of through the tunnel. The port right after the local peer relay range is
     * therefore used for the tunneled client.
     */
    @Override
    @JsonIgnore
    public int getSonoBusUdpPort() {
        if (isSonoBusTunnelEnabled()) {
            return getSonoBusTunnelPeerPort() + getSonoBusTunnelMaxPeerPorts();
        }
        return super.getSonoBusUdpPort();
    }

    /**
     * @return true when SonoBus itself connects to the local MPM tunnel instead of the server
     *         connection server
     */
    @JsonIgnore
    public boolean isSonoBusTunnelEnabled() {
        return getTransport() == RemoteTransportMode.WEBSOCKET && getSonoBusServerMode() == SonoBusServerMode.PRIVATE;
    }

    /**
     * Local SonoBus connection server endpoint served by the MPM tunnel client.
     */
    @JsonIgnore
    public String getSonoBusTunnelServer() {
        return formatServer("127.0.0.1", getSonoBusTunnelLocalPort());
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
        copy.sonoBusTunnelLocalPort = sonoBusTunnelLocalPort;
        copy.sonoBusTunnelPeerPort = sonoBusTunnelPeerPort;
        copy.sonoBusTunnelMaxPeerPorts = sonoBusTunnelMaxPeerPorts;
        copy.sonoBusTunnelAdvertiseHost = sonoBusTunnelAdvertiseHost;
        copy.clientId = clientId;
        copy.sonoBusJitterProfile = sonoBusJitterProfile;
        copy.sonoBusMode = sonoBusMode;
        copy.sonoBusServerOverride = sonoBusServerOverride;
        return copy;
    }
}
