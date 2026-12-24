package com.hypercube.mpm.api;

import com.hypercube.mpm.app.websocket.SpringWebSocketServerAdapter;
import com.hypercube.workshop.midiworkshop.api.ports.remote.server.NetworkServer;
import com.hypercube.workshop.midiworkshop.api.ports.remote.server.WebSocketNetworkServer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Wires the API WebSocket bridge to the Spring WebSocket endpoint of MPM.
 */
@Configuration
public class RemoteWebSocketConfig {
    @Bean
    WebSocketNetworkServer webSocketNetworkServer(NetworkServer networkServer,
                                                  SpringWebSocketServerAdapter serverFactory) {
        return new WebSocketNetworkServer(networkServer, serverFactory);
    }
}
