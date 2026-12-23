package com.hypercube.mpm.app;

import java.util.List;

/**
 * The unique remote access session currently running on this MPM server.
 * <p>A session is created by {@code POST /server/start} with a {@code GRANTED} scope, or by
 * {@code Server > Start server} with an {@code ALL} scope, and destroyed by {@code stop}. There
 * is never more than one active session at a time.</p>
 */
public record ManagedSession(String sessionName, String password, ManagedSessionScope scope,
                             List<String> grantedSynths) {
    public ManagedSession {
        grantedSynths = grantedSynths == null ? List.of() : List.copyOf(grantedSynths);
    }

    public boolean isScoped() {
        return scope == ManagedSessionScope.GRANTED;
    }
}
