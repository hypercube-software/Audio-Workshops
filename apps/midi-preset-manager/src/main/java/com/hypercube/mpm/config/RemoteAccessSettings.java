package com.hypercube.mpm.config;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Getter;
import lombok.Setter;

/**
 * Root remote access configuration stored in {@code remote-access.yaml}.
 * <p>It is split into a {@code server} section (MPM MIDI server, control API and SonoBus
 * server) and a {@code client} section (SonoBus launched alone on the client side).</p>
 */
@Getter
@Setter
@JsonIgnoreProperties(ignoreUnknown = true)
public class RemoteAccessSettings {
    private ServerSettings server = new ServerSettings();
    private ClientSettings client = new ClientSettings();

    public RemoteAccessSettings copy() {
        RemoteAccessSettings copy = new RemoteAccessSettings();
        copy.server = server == null ? new ServerSettings() : server.copy();
        copy.client = client == null ? new ClientSettings() : client.copy();
        return copy;
    }
}
