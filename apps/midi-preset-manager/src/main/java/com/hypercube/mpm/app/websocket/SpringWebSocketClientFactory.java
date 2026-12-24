package com.hypercube.mpm.app.websocket;

import com.hypercube.workshop.midiworkshop.api.ports.remote.websocket.MidiWebSocketClient;
import com.hypercube.workshop.midiworkshop.api.ports.remote.websocket.MidiWebSocketClientFactory;
import com.hypercube.workshop.midiworkshop.api.ports.remote.websocket.MidiWebSocketListener;
import com.hypercube.workshop.midiworkshop.api.ports.remote.websocket.MidiWebSocketSession;
import jakarta.websocket.ContainerProvider;
import jakarta.websocket.WebSocketContainer;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.BinaryMessage;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.WebSocketHttpHeaders;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.client.standard.StandardWebSocketClient;
import org.springframework.web.socket.handler.AbstractWebSocketHandler;

import java.net.URI;
import java.nio.ByteBuffer;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Spring WebSocket client implementation of the API client SPI. MPM uses the same Spring
 * WebSocket stack for its optional HTTP transport and the server endpoint.
 */
@Slf4j
@Component
public class SpringWebSocketClientFactory implements MidiWebSocketClientFactory {
    private static final int MAX_BINARY_MESSAGE_SIZE = 1024 * 1024;

    @Override
    public MidiWebSocketClient create() {
        return new SpringWebSocketClient();
    }

    private static final class SpringWebSocketClient implements MidiWebSocketClient {
        private final Object lock = new Object();
        private final AtomicBoolean closed = new AtomicBoolean(false);
        private volatile SpringWebSocketSession session;

        @Override
        public void connect(URI uri, Map<String, String> headers, MidiWebSocketListener listener) {
            WebSocketContainer container;
            try {
                container = ContainerProvider.getWebSocketContainer();
                container.setDefaultMaxBinaryMessageBufferSize(MAX_BINARY_MESSAGE_SIZE);
                container.setDefaultMaxTextMessageBufferSize(MAX_BINARY_MESSAGE_SIZE);
            } catch (RuntimeException e) {
                listener.onError(null, e);
                return;
            }
            StandardWebSocketClient client = new StandardWebSocketClient(container);
            WebSocketHttpHeaders httpHeaders = new WebSocketHttpHeaders();
            if (headers != null) {
                headers.forEach(httpHeaders::add);
            }
            SpringWebSocketSession[] wrapper = new SpringWebSocketSession[1];
            AbstractWebSocketHandler handler = new AbstractWebSocketHandler() {
                @Override
                public void afterConnectionEstablished(WebSocketSession webSocketSession) {
                    SpringWebSocketSession current = new SpringWebSocketSession(webSocketSession);
                    wrapper[0] = current;
                    synchronized (lock) {
                        session = current;
                        if (closed.get()) {
                            current.close();
                            return;
                        }
                    }
                    listener.onOpen(current);
                }

                @Override
                protected void handleBinaryMessage(WebSocketSession webSocketSession, BinaryMessage message) {
                    SpringWebSocketSession current = wrapper[0];
                    if (current == null) {
                        return;
                    }
                    ByteBuffer payload = message.getPayload();
                    byte[] bytes = new byte[payload.remaining()];
                    payload.get(bytes);
                    listener.onBinary(current, bytes);
                }

                @Override
                public void handleTransportError(WebSocketSession webSocketSession, Throwable exception) {
                    SpringWebSocketSession current = wrapper[0];
                    if (current == null) {
                        listener.onError(null, exception);
                    } else {
                        listener.onError(current, exception);
                    }
                }

                @Override
                public void afterConnectionClosed(WebSocketSession webSocketSession, CloseStatus status) {
                    SpringWebSocketSession current = wrapper[0];
                    if (current != null) {
                        listener.onClose(current);
                    }
                }
            };
            try {
                CompletableFuture<WebSocketSession> future = client.execute(handler, httpHeaders, uri);
                future.whenComplete((webSocketSession, error) -> {
                    if (error != null) {
                        if (wrapper[0] == null) {
                            listener.onError(null, error);
                        } else {
                            listener.onError(wrapper[0], error);
                        }
                    }
                });
            } catch (RuntimeException e) {
                listener.onError(null, e);
            }
        }

        @Override
        public void close() {
            closed.set(true);
            SpringWebSocketSession current;
            synchronized (lock) {
                current = session;
                session = null;
            }
            if (current != null) {
                current.close();
            }
        }
    }
}
