package com.hypercube.workshop.midiworkshop.api.ports.remote.client.transport;

import com.hypercube.workshop.midiworkshop.api.errors.RemoteDeviceError;
import com.hypercube.workshop.midiworkshop.api.ports.remote.msg.NetWorkMessageOrigin;
import com.hypercube.workshop.midiworkshop.api.ports.remote.msg.NetworkMessage;
import com.hypercube.workshop.midiworkshop.api.ports.remote.msg.QuerySessionNetworkMessage;
import com.hypercube.workshop.midiworkshop.api.ports.remote.msg.SessionConfigNetworkMessage;
import com.hypercube.workshop.midiworkshop.api.ports.remote.websocket.MidiWebSocketClient;
import com.hypercube.workshop.midiworkshop.api.ports.remote.websocket.MidiWebSocketClientFactory;
import com.hypercube.workshop.midiworkshop.api.ports.remote.websocket.MidiWebSocketListener;
import com.hypercube.workshop.midiworkshop.api.ports.remote.websocket.MidiWebSocketSession;

import java.net.URI;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

/**
 * One-shot WebSocket client for the MPM session discovery exchange
 * ({@code QUERY_SESSION} → {@code SESSION_CONFIG}) when the client uses the HTTP transport.
 */
public final class WebSocketSessionQuery {
    private WebSocketSessionQuery() {
    }

    public static SessionConfigNetworkMessage query(String host, int port, String sessionName, String password) {
        MidiWebSocketClientFactory factory = RemoteTransportRegistry.getWebSocketClientFactory();
        if (factory == null) {
            throw new RemoteDeviceError("No WebSocket client adapter is configured for MPM over HTTP", null);
        }
        URI uri = RemoteTransportRegistry.webSocketUri(host, port);
        CountDownLatch done = new CountDownLatch(1);
        SessionConfigNetworkMessage[] response = new SessionConfigNetworkMessage[1];
        Throwable[] error = new Throwable[1];
        MidiWebSocketClient client = factory.create();
        MidiWebSocketListener listener = new MidiWebSocketListener() {
            @Override
            public void onOpen(MidiWebSocketSession session) {
                try {
                    session.sendBinary(new QuerySessionNetworkMessage(NetWorkMessageOrigin.WEBSOCKET, password, sessionName)
                            .serialize());
                } catch (RuntimeException e) {
                    error[0] = e;
                    done.countDown();
                }
            }

            @Override
            public void onBinary(MidiWebSocketSession session, byte[] payload) {
                try {
                    NetworkMessage message = NetworkMessage.deserialize(NetWorkMessageOrigin.WEBSOCKET, payload);
                    if (message instanceof SessionConfigNetworkMessage config) {
                        response[0] = config;
                        done.countDown();
                    }
                } catch (RuntimeException e) {
                    error[0] = e;
                    done.countDown();
                }
            }

            @Override
            public void onClose(MidiWebSocketSession session) {
                if (done.getCount() > 0) {
                    error[0] = new RemoteDeviceError("WebSocket connection closed before the session config response", null);
                    done.countDown();
                }
            }

            @Override
            public void onError(MidiWebSocketSession session, Throwable throwable) {
                if (done.getCount() > 0) {
                    error[0] = throwable == null ? new RemoteDeviceError("WebSocket connection failed", null) : throwable;
                    done.countDown();
                }
            }
        };
        try {
            client.connect(uri, Map.of(), listener);
            if (!done.await(5, TimeUnit.SECONDS)) {
                throw new RemoteDeviceError("Timed out querying MPM session on " + uri, null);
            }
            if (error[0] != null) {
                throw new RemoteDeviceError("Unable to query the MPM session at %s:%d: %s".formatted(host, port, error[0].getMessage()), error[0]);
            }
            if (response[0] == null) {
                throw new RemoteDeviceError("Unexpected empty response from MPM server %s:%d".formatted(host, port), null);
            }
            return response[0];
        } catch (InterruptedException e) {
            Thread.currentThread()
                    .interrupt();
            throw new RemoteDeviceError("Interrupted while querying the MPM session at %s:%d".formatted(host, port), e);
        } finally {
            try {
                client.close();
            } catch (RuntimeException ignored) {
            }
        }
    }
}
