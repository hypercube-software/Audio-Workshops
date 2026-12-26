package com.hypercube.mpm.config;

/**
 * Server access mode, from the least exposed to the most exposed.
 */
public enum ServerAccessMode {
    /**
     * WebSocket only: MPM and SonoBus traffic are tunnelled over the MPM WebSocket. The server
     * public address is never disclosed.
     */
    WEB,
    /**
     * MPM is reached over the WebSocket, then the server announces its SonoBus address to the
     * client during session discovery. SonoBus traffic is direct.
     */
    WEB_DIRECT,
    /**
     * Direct access: MPM uses its TCP+UDP port and SonoBus is reached directly. The server
     * announces its SonoBus address to the client during session discovery.
     */
    DIRECT;

    /**
     * @return true when remote MPM clients use the WebSocket endpoint
     */
    public boolean usesWebSocket() {
        return this != DIRECT;
    }
}
