package com.hypercube.workshop.midiworkshop.api.ports.remote.server;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Holds the network server password.
 * <p>The password is intentionally kept in clear text in memory and in the configuration: the
 * goal is only to prevent an unauthorized user from opening a session, not to protect a secret
 * against a local attacker. Every password change increments a generation; sessions remember the
 * generation they were opened with, which makes it trivial to expire the sessions bound to an old
 * password.</p>
 */
public class NetworkServerSecurity {
    private record Credentials(boolean enabled, byte[] password, long generation) {
    }

    private final AtomicLong nextGeneration = new AtomicLong();
    private final AtomicReference<Credentials> credentials = new AtomicReference<>();

    public NetworkServerSecurity(String initialPassword) {
        setPassword(initialPassword);
    }

    /**
     * Change the password and return the new generation.
     * <p>A blank or {@code null} password disables authentication. The generation is incremented
     * even when authentication is disabled, so sessions opened before the change are expired.</p>
     */
    public long setPassword(String password) {
        long generation = nextGeneration.incrementAndGet();
        boolean enabled = password != null && !password.isEmpty();
        byte[] bytes = enabled ? password.getBytes(StandardCharsets.UTF_8) : new byte[0];
        credentials.set(new Credentials(enabled, bytes, generation));
        return generation;
    }

    /**
     * @return true when the password is correct, or when authentication is disabled
     */
    public boolean authenticate(String candidate) {
        Credentials current = credentials.get();
        if (!current.enabled()) {
            return true;
        }
        if (candidate == null) {
            return false;
        }
        // Constant time compare: cheap here (one call per session opening, not per MIDI message).
        return MessageDigest.isEqual(current.password(), candidate.getBytes(StandardCharsets.UTF_8));
    }

    public boolean isEnabled() {
        return credentials.get()
                .enabled();
    }

    /**
     * Generation of the current password. Sessions opened with another generation must be closed.
     */
    public long getGeneration() {
        return credentials.get()
                .generation();
    }
}
