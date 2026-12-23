package com.hypercube.mpm.app;

import lombok.experimental.StandardException;

/**
 * Raised when remote access cannot start because a session is already running.
 */
@StandardException
public class RemoteAccessConflictException extends RuntimeException {
}
