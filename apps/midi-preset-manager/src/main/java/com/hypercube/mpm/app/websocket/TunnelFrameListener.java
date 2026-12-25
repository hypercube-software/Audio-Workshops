package com.hypercube.mpm.app.websocket;

/**
 * Listener of the SonoBus tunnel channel multiplexed on the shared MPM WebSocket.
 */
public interface TunnelFrameListener {
    /**
     * Called each time the physical WebSocket carrying the tunnel is open (initial connection and
     * reconnections). The attachment is passed so the listener can send its handshake frame even
     * when the WebSocket was already open when it attached.
     */
    void onTunnelOpen(TunnelAttachment attachment);

    /**
     * Called with the raw payload of each tunnel frame received from the peer.
     */
    void onTunnelBinary(byte[] payload);

    /**
     * Called when the physical WebSocket is closed, lost or could not be connected.
     */
    void onTunnelClosed(String reason);
}
