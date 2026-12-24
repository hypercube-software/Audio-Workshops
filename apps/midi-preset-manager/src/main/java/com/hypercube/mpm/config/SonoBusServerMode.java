package com.hypercube.mpm.config;

/**
 * Which SonoBus connection server (chat server) is used by the server and the client.
 * <p>{@link #PUBLIC} uses the official SonoBus server. {@link #PRIVATE} uses the embedded
 * connection server of SonoBus running on the MPM server (port 10999 on all interfaces).</p>
 */
public enum SonoBusServerMode {
    PUBLIC,
    PRIVATE;

    /**
     * Human-readable label shown in the settings dialogs.
     */
    public String label() {
        return this == PUBLIC ? "Public" : "Private";
    }
}
