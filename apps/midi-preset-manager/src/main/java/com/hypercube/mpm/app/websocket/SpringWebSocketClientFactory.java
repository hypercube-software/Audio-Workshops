package com.hypercube.mpm.app.websocket;

import com.hypercube.workshop.midiworkshop.api.ports.remote.websocket.MidiWebSocketClient;
import com.hypercube.workshop.midiworkshop.api.ports.remote.websocket.MidiWebSocketClientFactory;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Spring WebSocket client adapter of the API client SPI. The physical WebSocket is owned by
 * {@link MpmWebSocketHub} so MPM MIDI sessions, session discovery and the SonoBus tunnel share
 * the same connection.
 */
@Component
@RequiredArgsConstructor
public class SpringWebSocketClientFactory implements MidiWebSocketClientFactory {
    private final MpmWebSocketHub hub;

    @Override
    public MidiWebSocketClient create() {
        return hub.createMidiClient();
    }
}
