package com.hypercube.workshop.midiworkshop.api.ports.remote.client;

import lombok.experimental.UtilityClass;

import java.util.concurrent.atomic.AtomicReference;

/**
 * Default password used by {@link NetworkMidiOutPort} when no explicit password is supplied.
 * <p>The password is only used when a session is opened. Changing it does not affect already
 * opened connections; the server expires them when its own password changes.</p>
 */
@UtilityClass
public class NetworkClientCredentials {
    private final AtomicReference<String> password = new AtomicReference<>();

    public void setPassword(String value) {
        password.set(value);
    }

    public String getPassword() {
        return password.get();
    }
}
