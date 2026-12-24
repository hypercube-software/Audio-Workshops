package com.hypercube.workshop.midiworkshop.api.ports.remote.server;

import com.hypercube.workshop.midiworkshop.api.ports.remote.msg.NetworkMessage;
import lombok.extern.slf4j.Slf4j;

import java.io.IOException;
import java.io.OutputStream;
import java.net.Socket;
import java.net.SocketAddress;

/**
 * Direct TCP implementation of {@link NetworkConnection}. The socket is used as-is by the
 * server; all writes are synchronized so the session dispatcher and protocol replies do not
 * interleave frames.
 */
@Slf4j
public class TcpConnection implements NetworkConnection {
    private final Socket socket;

    public TcpConnection(Socket socket) {
        this.socket = socket;
    }

    public Socket getSocket() {
        return socket;
    }

    @Override
    public SocketAddress remoteAddress() {
        return socket == null ? null : socket.getRemoteSocketAddress();
    }

    @Override
    public boolean isOpen() {
        return socket != null && !socket.isClosed() && socket.isConnected();
    }

    @Override
    public void send(NetworkMessage message) {
        if (!isOpen()) {
            return;
        }
        try {
            synchronized (socket) {
                OutputStream out = socket.getOutputStream();
                message.serialize(out);
                out.flush();
            }
        } catch (IOException e) {
            log.warn("Unable to send {} to {}: {}", message.getType(), remoteAddress(), e.getMessage());
        }
    }

    @Override
    public void close() {
        if (socket == null || socket.isClosed()) {
            return;
        }
        try {
            // Send FIN after any queued CLOSE_SESSION frame. Closing a socket with a concurrent
            // reader on Windows can otherwise turn the close into a RST and drop the last frame.
            socket.shutdownOutput();
        } catch (IOException e) {
            log.debug("Error shutting down TCP output {}", remoteAddress(), e);
        }
        try {
            socket.close();
        } catch (IOException e) {
            log.debug("Error closing TCP connection {}", remoteAddress(), e);
        }
    }
}
