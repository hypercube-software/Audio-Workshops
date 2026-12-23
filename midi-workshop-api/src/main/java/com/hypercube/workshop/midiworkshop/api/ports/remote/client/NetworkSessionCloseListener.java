package com.hypercube.workshop.midiworkshop.api.ports.remote.client;

/**
 * Notified when a network session is gracefully closed by the server.
 * <p>Unlike a connection loss, this is an intentional shutdown: the client must not try to
 * reconnect and can release its remote devices normally.</p>
 */
@FunctionalInterface
public interface NetworkSessionCloseListener {
    /**
     * @param definition remote device definition, for instance {@code host:port:deviceName}
     */
    void onSessionClosedByServer(String definition);
}
