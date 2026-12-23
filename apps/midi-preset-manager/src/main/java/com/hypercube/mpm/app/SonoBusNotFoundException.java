package com.hypercube.mpm.app;

import lombok.experimental.StandardException;

/**
 * Raised when the official SonoBus application cannot be located on the machine.
 */
@StandardException
public class SonoBusNotFoundException extends RuntimeException {
}
