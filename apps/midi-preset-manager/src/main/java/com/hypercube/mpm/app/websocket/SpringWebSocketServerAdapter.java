package com.hypercube.mpm.app.websocket;

import com.hypercube.workshop.midiworkshop.api.ports.remote.websocket.MidiWebSocketListener;
import com.hypercube.workshop.midiworkshop.api.ports.remote.websocket.MidiWebSocketServer;
import com.hypercube.workshop.midiworkshop.api.ports.remote.websocket.MidiWebSocketServerFactory;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * Spring WebSocket implementation of the API server SPI. The endpoint is mapped on the embedded
 * Tomcat of the remote control API; {@code start(port)} only enables the handler because the
 * listener cannot bind its own port.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class SpringWebSocketServerAdapter implements MidiWebSocketServerFactory {
    private final SpringMpmWebSocketHandler handler;

    @Override
    public MidiWebSocketServer create(MidiWebSocketListener listener) {
        return new MidiWebSocketServer() {
            @Override
            public void start(int port) {
                handler.attach(listener);
                log.info("Spring WebSocket handler enabled on /mpm (embedded HTTP server port {})", port);
            }

            @Override
            public void stop() {
                handler.detach();
                log.info("Spring WebSocket handler disabled");
            }
        };
    }
}
