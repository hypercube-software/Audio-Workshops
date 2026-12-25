package com.hypercube.mpm.app.websocket;

/**
 * Handle of the tunnel channel of a shared MPM WebSocket. It never closes the shared WebSocket by
 * itself: detaching removes the tunnel listener and lets the hub close the physical connection
 * when nothing else uses it.
 */
public interface TunnelAttachment {
    boolean isOpen();

    /**
     * Sends one already encoded tunnel frame. Returns false when the shared WebSocket is not open.
     */
    boolean send(byte[] payload);

    /**
     * Waits until the shared WebSocket is open, or until the timeout expires.
     */
    boolean awaitOpen(long timeoutMs) throws InterruptedException;

    /**
     * Detaches this tunnel channel from the shared WebSocket.
     */
    void detach();
}
