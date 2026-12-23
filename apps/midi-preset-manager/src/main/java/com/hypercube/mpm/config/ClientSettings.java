package com.hypercube.mpm.config;

import lombok.Getter;
import lombok.Setter;

/**
 * Client-side remote access settings. A client only needs the MPM server host and port, the
 * session name and the session password. The SonoBus connection server is optional: when it is
 * left empty, MPM derives {@code <mpmHost>:10999} so the client uses the embedded connection
 * server of the remote MPM server.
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
        // Empty means automatic: <mpmHost>:10999, or aoo.sonobus.net:10998 when no host is set.
        setSonoBusServer("");
    }

    @Override
    public boolean isClientMode() {
        return true;
    }

    public ClientSettings copy() {
        ClientSettings copy = new ClientSettings();
        copySonoBusFieldsTo(copy);
        copy.mpmHost = mpmHost;
        copy.mpmPort = mpmPort;
        return copy;
    }

    /**
     * Resolve the SonoBus connection server actually passed to SonoBus.
     * <p>An explicit value wins. Otherwise the embedded connection server of the MPM server is
     * used when its host is known, falling back to the public SonoBus server.</p>
     */
    public String resolveSonoBusServer() {
        String configured = getSonoBusServer();
        if (configured != null && !configured.isBlank()) {
            return configured.trim();
        }
        String host = mpmHost == null ? "" : mpmHost.trim();
        if (!host.isEmpty()) {
            return host + ":10999";
        }
        return "aoo.sonobus.net:10998";
    }
}
