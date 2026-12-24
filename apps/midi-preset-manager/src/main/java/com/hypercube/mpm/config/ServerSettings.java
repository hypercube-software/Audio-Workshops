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
     * TCP and UDP port of the MPM MIDI network server. The control API port and the SonoBus
     * UDP port are derived from it.
     */
    private int mpmPort = 10192;
    /**
     * True when MPM starts SonoBus together with the MIDI network server.
     */
    private boolean launchSonoBus = true;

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
        return getSonoBusServerMode() == SonoBusServerMode.PUBLIC
                ? PUBLIC_SONOBUS_SERVER
                : PRIVATE_LOCAL_SONOBUS_SERVER;
    }

    public ServerSettings copy() {
        ServerSettings copy = new ServerSettings();
        copySonoBusFieldsTo(copy);
        copy.mpmPort = mpmPort;
        copy.launchSonoBus = launchSonoBus;
        return copy;
    }
}
