package com.hypercube.mpm.config;

import com.fasterxml.jackson.annotation.JsonIgnore;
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
        return copy;
    }
}
