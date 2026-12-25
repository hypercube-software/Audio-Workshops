package com.hypercube.mpm.config;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.hypercube.workshop.midiworkshop.api.ports.remote.client.transport.RemoteTransportMode;
import lombok.Getter;
import lombok.Setter;

/**
 * Server-side remote access settings. The session scope (all synthesizers or a granted list) is
 * defined when a {@code ManagedSession} is started and is not persisted here.
 */
@Getter
@Setter
public class ServerSettings extends SonoBusLaunchSettings {
    /**
     * Public host name or IP address that clients use to reach this MPM server.
     * <p>In {@link SonoBusServerMode#PRIVATE} mode the server's own SonoBus process also connects
     * to the embedded connection server through this host instead of {@code 127.0.0.1}, so the
     * address advertised to remote peers is reachable (provided the router supports NAT
     * loopback/hairpin).</p>
     */
    private String mpmHost = "";
    /**
     * Optional host name or IP address advertised to clients for the direct SonoBus connection
     * server in {@link SonoBusServerMode#PRIVATE} mode. Empty means MPM detects its public IPv4
     * address automatically.
     */
    private String sonoBusPublicHost = "";
    /**
     * TCP and UDP port of the MPM MIDI network server. The control API port and the SonoBus
     * UDP port are derived from it.
     */
    private int mpmPort = 10192;
    /**
     * True when MPM starts SonoBus together with the MIDI network server.
     */
    private boolean launchSonoBus = true;
    /**
     * Server transport mode. {@code WEBSOCKET} means the server is published through its
     * WebSocket endpoint (for example Cloudflare Tunnel): with a PRIVATE SonoBus connection server,
     * SonoBus traffic is tunnelled over that WebSocket and no public IP or inbound port is used.
     */
    private RemoteTransportMode transport = RemoteTransportMode.DIRECT;

    public ServerSettings() {
        setSonoBusHeadless(false);
    }

    @Override
    public boolean isClientMode() {
        return false;
    }

    /**
     * The control API listening port is always the MPM server port plus one.
     */
    @JsonIgnore
    public int getApiPort() {
        return mpmPort + 1;
    }

    @Override
    @JsonIgnore
    public String getSonoBusServer() {
        if (getSonoBusServerMode() == SonoBusServerMode.PUBLIC) {
            return PUBLIC_SONOBUS_SERVER;
        }
        if (isSonoBusTunnelEnabled()) {
            return PRIVATE_LOCAL_SONOBUS_SERVER;
        }
        String host = mpmHost == null ? "" : mpmHost.trim();
        return formatServer(host.isEmpty() ? "127.0.0.1" : host, PRIVATE_SONOBUS_PORT);
    }

    /**
     * @return true when the server tunnelled SonoBus traffic over the /mpm WebSocket
     */
    @JsonIgnore
    public boolean isSonoBusTunnelEnabled() {
        return getTransport() == RemoteTransportMode.WEBSOCKET && getSonoBusServerMode() == SonoBusServerMode.PRIVATE;
    }

    public ServerSettings copy() {
        ServerSettings copy = new ServerSettings();
        copySonoBusFieldsTo(copy);
        copy.mpmHost = mpmHost;
        copy.sonoBusPublicHost = sonoBusPublicHost;
        copy.mpmPort = mpmPort;
        copy.launchSonoBus = launchSonoBus;
        copy.transport = transport;
        return copy;
    }
}
