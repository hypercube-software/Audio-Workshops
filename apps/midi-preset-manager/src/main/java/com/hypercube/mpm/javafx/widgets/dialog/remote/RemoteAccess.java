package com.hypercube.mpm.javafx.widgets.dialog.remote;

/**
 * Credentials of a remote MIDI server.
 *
 * @param host     server host name or IP address
 * @param port     server TCP/UDP port
 * @param password password sent when the session is opened, {@code null} when authentication is disabled
 */
public record RemoteAccess(String host, int port, String password) {
}
