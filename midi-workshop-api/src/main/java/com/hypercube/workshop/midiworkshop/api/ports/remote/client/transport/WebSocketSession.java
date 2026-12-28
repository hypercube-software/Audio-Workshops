package com.hypercube.workshop.midiworkshop.api.ports.remote.client.transport;

import com.hypercube.workshop.midiworkshop.api.CustomMidiEvent;
import com.hypercube.workshop.midiworkshop.api.errors.RemoteDeviceError;
import com.hypercube.workshop.midiworkshop.api.ports.remote.msg.ClockTempoNetworkMessage;
import com.hypercube.workshop.midiworkshop.api.ports.remote.msg.CloseSessionNetworkMessage;
import com.hypercube.workshop.midiworkshop.api.ports.remote.msg.MidiNetworkMessage;
import com.hypercube.workshop.midiworkshop.api.ports.remote.msg.NetWorkMessageOrigin;
import lombok.extern.slf4j.Slf4j;

/**
 * Logical session multiplexed on the shared WebSocket of {@link WebSocketTransport}. It does not
 * own a socket: the transport connects, reconnects and dispatches messages by {@code networkId}.
 */
@Slf4j
public class WebSocketSession extends AbstractMidiSession {
    WebSocketSession(WebSocketTransport transport, SessionParameters parameters, MidiSessionListener listener) {
        super(transport, parameters, listener);
    }

    @Override
    protected NetWorkMessageOrigin origin() {
        return NetWorkMessageOrigin.WEBSOCKET;
    }

    @Override
    public void open() {
        ((WebSocketTransport) transport).openSessionOnConnection(this);
    }

    @Override
    public boolean isConnected() {
        return !closed.get() && ((WebSocketTransport) transport).isConnected();
    }

    @Override
    public void sendMidi(CustomMidiEvent event) {
        if (!isConnected()) {
            log.debug("WebSocket connection to {} is being restored, MIDI event dropped", definition);
            return;
        }
        MidiNetworkMessage msg = midiMessage(event);
        try {
            ((WebSocketTransport) transport).sendForSession(this, msg);
        } catch (RuntimeException e) {
            ((WebSocketTransport) transport).onConnectionLost(((WebSocketTransport) transport).currentGeneration());
            throw new RemoteDeviceError("Unable to send MIDI message to %s: %s".formatted(definition, e.getMessage()), e);
        }
    }

    @Override
    public void sendClockTempo(boolean active, long tickPeriodNanos) {
        if (!isConnected()) {
            return;
        }
        ClockTempoNetworkMessage msg = clockTempoMessage(active, tickPeriodNanos);
        try {
            ((WebSocketTransport) transport).sendForSession(this, msg);
        } catch (RuntimeException e) {
            ((WebSocketTransport) transport).onConnectionLost(((WebSocketTransport) transport).currentGeneration());
            log.debug("Unable to send clock tempo for {}: {}", definition, e.getMessage());
        }
    }

    @Override
    public void sendPong(long pingId) {
        if (!isConnected()) {
            return;
        }
        try {
            ((WebSocketTransport) transport).sendForSession(this, pongMessage(pingId));
        } catch (RuntimeException e) {
            ((WebSocketTransport) transport).onConnectionLost(((WebSocketTransport) transport).currentGeneration());
            log.debug("Unable to send pong for {}: {}", definition, e.getMessage());
        }
    }

    @Override
    protected void doClose() {
        WebSocketTransport ws = (WebSocketTransport) transport;
        if (!terminal.get() && ws.isConnected()) {
            try {
                ws.sendForSession(this, new CloseSessionNetworkMessage(NetWorkMessageOrigin.WEBSOCKET, networkId));
            } catch (RuntimeException e) {
                log.debug("Unable to send close session to {}: {}", definition, e.getMessage());
            }
        }
        log.info("Close WebSocket session from {}", definition);
    }
}
