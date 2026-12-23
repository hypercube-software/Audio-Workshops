package com.hypercube.workshop.midiworkshop.api.ports.remote.msg;

/**
 * Outcome of a {@link QuerySessionNetworkMessage} sent by a remote client.
 */
public enum SessionConfigStatus {
    OK,
    AUTHENTICATION_FAILED,
    SESSION_MISMATCH,
    SESSION_NOT_ACTIVE,
    UNSUPPORTED_VERSION
}
