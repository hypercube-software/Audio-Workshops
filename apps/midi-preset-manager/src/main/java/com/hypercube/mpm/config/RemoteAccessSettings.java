package com.hypercube.mpm.config;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

/**
 * Root remote access configuration stored in the {@code remoteAccess} section of {@code mpm-settings.yml}.
 * <p>It is split into a {@code server} section (MPM MIDI server, control API and SonoBus
 * server) and a {@code client} section (SonoBus launched alone on the client side).</p>
 */
@Getter
@Setter
@JsonIgnoreProperties(ignoreUnknown = true)
public class RemoteAccessSettings {
    private ServerSettings server = new ServerSettings();
    private ClientSettings client = new ClientSettings();
    /**
     * Most recently used host names entered in the server/client settings dialogs, newest first.
     */
    private List<String> hostHistory = new ArrayList<>();

    public RemoteAccessSettings copy() {
        RemoteAccessSettings copy = new RemoteAccessSettings();
        copy.server = server == null ? new ServerSettings() : server.copy();
        copy.client = client == null ? new ClientSettings() : client.copy();
        copy.hostHistory = hostHistory == null ? new ArrayList<>() : new ArrayList<>(hostHistory);
        return copy;
    }
}
