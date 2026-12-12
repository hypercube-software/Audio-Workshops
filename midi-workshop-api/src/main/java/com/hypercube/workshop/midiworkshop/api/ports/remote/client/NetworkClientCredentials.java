package com.hypercube.workshop.midiworkshop.api.ports.remote.client;

import lombok.experimental.UtilityClass;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Passwords used by {@link NetworkMidiOutPort} when a session is opened.
 * <p>A password can be bound to a specific remote device definition (for instance
 * {@code hypercube.serverpit.com:10192:DS-330}) or set as the default for all connections.
 * The per-definition password wins, which allows a single application to reach several servers
 * with different credentials.</p>
 * <p>The password is only used when a session is opened. Changing it does not affect already
 * opened connections; the server expires them when its own password changes.</p>
 */
@UtilityClass
public class NetworkClientCredentials {
    private final AtomicReference<String> defaultPassword = new AtomicReference<>();
    private final Map<String, String> passwords = new ConcurrentHashMap<>();

    /**
     * Set the default password, used when no password is bound to the definition.
     * <p>A null or blank value disables the fallback.</p>
     */
    public void setPassword(String value) {
        defaultPassword.set(blankToNull(value));
    }

    public String getPassword() {
        return defaultPassword.get();
    }

    /**
     * Bind a password to a remote device definition.
     * <p>A null or blank value removes the binding.</p>
     */
    public void setPassword(String definition, String password) {
        if (definition == null) {
            return;
        }
        String value = blankToNull(password);
        if (value == null) {
            passwords.remove(definition);
        } else {
            passwords.put(definition, value);
        }
    }

    /**
     * @return the password bound to the definition, or the default password
     */
    public String getPassword(String definition) {
        return Optional.ofNullable(definition)
                .map(passwords::get)
                .orElseGet(defaultPassword::get);
    }

    /**
     * Forget every password. Called when the device library is reloaded.
     */
    public void clear() {
        passwords.clear();
        defaultPassword.set(null);
    }

    private String blankToNull(String value) {
        return value == null || value.isEmpty() ? null : value;
    }
}
