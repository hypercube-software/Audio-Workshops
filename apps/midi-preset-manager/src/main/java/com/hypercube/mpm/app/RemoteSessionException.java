package com.hypercube.mpm.app;

import lombok.experimental.StandardException;

/**
 * Raised when the client cannot query or apply the remote access session of the MPM server.
 */
@StandardException
public class RemoteSessionException extends RuntimeException {
}
