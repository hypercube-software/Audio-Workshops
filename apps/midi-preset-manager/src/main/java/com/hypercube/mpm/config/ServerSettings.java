package com.hypercube.mpm.config;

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
     * TCP and UDP port of the MPM MIDI network server.
     */
    private int mpmPort = 10192;
    /**
     * TCP port of the HTTP remote control API, listening on all network interfaces.
     */
    private int apiPort = 10193;
    /**
     * True when MPM starts SonoBus together with the MIDI network server.
     */
    private boolean launchSonoBus = true;

    public ServerSettings() {
        setSonoBusServer("127.0.0.1:10999");
        setSonoBusHeadless(false);
    }

    @Override
    public boolean isClientMode() {
        return false;
    }

    public ServerSettings copy() {
        ServerSettings copy = new ServerSettings();
        copySonoBusFieldsTo(copy);
        copy.mpmPort = mpmPort;
        copy.apiPort = apiPort;
        copy.launchSonoBus = launchSonoBus;
        return copy;
    }
}
