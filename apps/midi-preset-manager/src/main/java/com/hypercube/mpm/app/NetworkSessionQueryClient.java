package com.hypercube.mpm.app;

import com.hypercube.workshop.midiworkshop.api.errors.MidiConfigError;
import com.hypercube.workshop.midiworkshop.api.ports.remote.msg.NetWorkMessageOrigin;
import com.hypercube.workshop.midiworkshop.api.ports.remote.msg.NetworkMessage;
import com.hypercube.workshop.midiworkshop.api.ports.remote.msg.QuerySessionNetworkMessage;
import com.hypercube.workshop.midiworkshop.api.ports.remote.msg.SessionConfigNetworkMessage;
import com.hypercube.workshop.midiworkshop.api.ports.remote.client.transport.RemoteTransportMode;
import com.hypercube.workshop.midiworkshop.api.ports.remote.client.transport.RemoteTransportRegistry;
import com.hypercube.workshop.midiworkshop.api.ports.remote.client.transport.WebSocketSessionQuery;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.OutputStream;
import java.net.ConnectException;
import java.net.InetSocketAddress;
import java.net.NoRouteToHostException;
import java.net.Socket;
import java.net.SocketTimeoutException;

/**
 * TCP client for the MPM session discovery exchange: send one
 * {@link QuerySessionNetworkMessage} and read the {@link SessionConfigNetworkMessage} response
 * on the same connection.
 */
@Component
public class NetworkSessionQueryClient {
    private static final int CONNECT_TIMEOUT_MS = 3000;
    private static final int READ_TIMEOUT_MS = 5000;

    public SessionConfigNetworkMessage query(String host, int port, String sessionName, String password) {
        if (RemoteTransportRegistry.getMode() == RemoteTransportMode.WEBSOCKET) {
            try {
                return WebSocketSessionQuery.query(host, port, sessionName, password);
            } catch (RuntimeException e) {
                throw new RemoteSessionException("Unable to query the MPM session at %s:%d: %s".formatted(host, port, e.getMessage()), e);
            }
        }
        try (Socket socket = new Socket()) {
            try {
                socket.connect(new InetSocketAddress(host, port), CONNECT_TIMEOUT_MS);
            } catch (ConnectException | SocketTimeoutException | NoRouteToHostException e) {
                throw new RemoteSessionException("Server is not listening yet. Please retry later.", e);
            }
            socket.setSoTimeout(READ_TIMEOUT_MS);
            OutputStream out = socket.getOutputStream();
            new QuerySessionNetworkMessage(NetWorkMessageOrigin.TCP, password, sessionName).serialize(out);
            out.flush();
            NetworkMessage response = NetworkMessage.deserialize(NetWorkMessageOrigin.TCP, socket.getInputStream());
            if (response instanceof SessionConfigNetworkMessage config) {
                return config;
            }
            throw new RemoteSessionException("Unexpected response from MPM server %s:%d: %s".formatted(host, port, response.getType()));
        } catch (IOException e) {
            throw new RemoteSessionException("Unable to query the MPM session at %s:%d: %s".formatted(host, port, e.getMessage()), e);
        } catch (MidiConfigError e) {
            throw new RemoteSessionException("Invalid response from the MPM server %s:%d: %s".formatted(host, port, e.getMessage()), e);
        }
    }
}
