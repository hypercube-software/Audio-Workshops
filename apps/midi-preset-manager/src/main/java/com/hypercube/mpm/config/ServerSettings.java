package com.hypercube.mpm.config;

import com.fasterxml.jackson.annotation.JsonIgnore;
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
     * Public host name or IP address that clients use to reach this MPM server in
     * {@link ServerAccessMode#DIRECT} mode.
     */
    private String mpmHost = "";
    /**
     * Optional host name or IP address advertised to clients for the direct SonoBus connection
     * server. Empty means MPM detects its public IPv4 address automatically.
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
     * Server access mode, from the least exposed to the most exposed: {@code WEB},
     * {@code WEB_DIRECT}, {@code DIRECT}.
     */
    private ServerAccessMode mode = ServerAccessMode.DIRECT;
    /**
     * Runtime-only public SonoBus endpoint resolved when the session starts (direct modes).
     * Never persisted.
     */
    @JsonIgnore
    private String sonoBusServerOverride = "";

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
        if (isSonoBusTunnelEnabled()) {
            return PRIVATE_LOCAL_SONOBUS_SERVER;
        }
        if (sonoBusServerOverride != null && !sonoBusServerOverride.isBlank()) {
            return sonoBusServerOverride.trim();
        }
        String host = mpmHost == null ? "" : mpmHost.trim();
        return formatServer(host.isEmpty() ? "127.0.0.1" : host, PRIVATE_SONOBUS_PORT);
    }

    /**
     * @return true when SonoBus traffic is tunnelled over the /mpm WebSocket
     */
    @JsonIgnore
    public boolean isSonoBusTunnelEnabled() {
        return getMode() == ServerAccessMode.WEB;
    }

    public ServerSettings copy() {
        ServerSettings copy = new ServerSettings();
        copySonoBusFieldsTo(copy);
        copy.mpmHost = mpmHost;
        copy.sonoBusPublicHost = sonoBusPublicHost;
        copy.mpmPort = mpmPort;
        copy.launchSonoBus = launchSonoBus;
        copy.mode = mode;
        return copy;
    }
}
