package com.hypercube.workshop.midiworkshop.api.ports.remote.client.transport;

import com.hypercube.workshop.midiworkshop.api.ports.remote.client.NetworkClientSession;
import com.hypercube.workshop.midiworkshop.api.ports.remote.msg.ClockTempoNetworkMessage;
import com.hypercube.workshop.midiworkshop.api.ports.remote.msg.CloseSessionNetworkMessage;
import com.hypercube.workshop.midiworkshop.api.ports.remote.msg.MidiNetworkMessage;
import com.hypercube.workshop.midiworkshop.api.ports.remote.msg.NetWorkMessageOrigin;
import com.hypercube.workshop.midiworkshop.api.ports.remote.msg.NetworkMessage;
import com.hypercube.workshop.midiworkshop.api.ports.remote.msg.PingNetworkMessage;
import com.hypercube.workshop.midiworkshop.api.ports.remote.msg.PlayoutDelayNetworkMessage;
import com.hypercube.workshop.midiworkshop.api.ports.remote.msg.PongNetworkMessage;
import com.hypercube.workshop.midiworkshop.api.ports.remote.msg.SessionErrorNetworkMessage;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;

import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Common state and inbound message handling of a logical remote session.
 */
@Slf4j
public abstract class AbstractMidiSession implements MidiSession {
    protected final AbstractMidiTransport transport;
    @Getter
    protected final long networkId;
    protected final String password;
    protected final String definition;
    protected final MidiSessionListener listener;
    protected final AtomicBoolean closed = new AtomicBoolean(false);
    protected final AtomicBoolean terminal = new AtomicBoolean(false);
    protected volatile boolean closedByServer;
    protected volatile boolean rejectedByServer;
    /**
     * Packet counter reset for every new physical connection, as in the historical TCP client.
     */
    protected volatile NetworkClientSession clientSession = new NetworkClientSession();

    protected AbstractMidiSession(AbstractMidiTransport transport, SessionParameters parameters, MidiSessionListener listener) {
        this.transport = transport;
        this.networkId = parameters.networkId();
        this.password = parameters.password();
        this.definition = parameters.definition();
        this.listener = listener;
    }

    protected NetworkClientSession resetClientSession() {
        NetworkClientSession fresh = new NetworkClientSession();
        clientSession = fresh;
        return fresh;
    }

    protected NetWorkMessageOrigin origin() {
        return transport.origin();
    }

    protected MidiNetworkMessage midiMessage(com.hypercube.workshop.midiworkshop.api.CustomMidiEvent event) {
        NetworkClientSession current = clientSession;
        long timestamp = current.timestampTicks();
        long sequence = current.getNextSequence();
        return new MidiNetworkMessage(origin(), networkId, timestamp, sequence, event);
    }

    protected ClockTempoNetworkMessage clockTempoMessage(boolean active, long tickPeriodNanos) {
        return new ClockTempoNetworkMessage(origin(), networkId, clientSession.getNextClockSequence(),
                active, tickPeriodNanos);
    }

    protected PongNetworkMessage pongMessage(long pingId) {
        return new PongNetworkMessage(origin(), networkId, pingId);
    }

    protected void handleInbound(NetworkMessage msg) {
        if (msg instanceof MidiNetworkMessage midiNetworkMessage) {
            if (midiNetworkMessage.getNetworkId() != networkId) {
                return;
            }
            listener.onMidiEvent(midiNetworkMessage.getEvent());
        } else if (msg instanceof CloseSessionNetworkMessage) {
            if (msg.getNetworkId() == networkId) {
                log.info("Network session for {} was gracefully closed by the server", definition);
                closedByServer = true;
                terminal.set(true);
                listener.onServerClosed();
            }
        } else if (msg instanceof PingNetworkMessage ping) {
            if (ping.getNetworkId() == networkId) {
                sendPong(ping.getPingId());
            }
        } else if (msg instanceof PlayoutDelayNetworkMessage delay) {
            if (delay.getNetworkId() == networkId) {
                listener.onPlayoutDelay(delay.getDelayMs());
            }
        } else if (msg instanceof SessionErrorNetworkMessage sessionError) {
            if (sessionError.getNetworkId() == networkId) {
                log.error("Network session rejected for '{}': {} ({})", definition, sessionError.getType(), sessionError.getReason());
                rejectedByServer = true;
                terminal.set(true);
                listener.onSessionRejected(sessionError);
            }
        } else {
            log.warn("Unexpected network message {} from server for {}", msg.getType(), definition);
        }
    }

    protected boolean canReconnect() {
        return !closed.get() && !terminal.get();
    }

    @Override
    public void close() {
        if (!closed.compareAndSet(false, true)) {
            return;
        }
        doClose();
        transport.removeSession(networkId, this);
    }

    public abstract void open();

    protected abstract void doClose();

    void closeQuietlyAfterOpenFailure() {
        if (closed.compareAndSet(false, true)) {
            try {
                doClose();
            } catch (RuntimeException e) {
                log.debug("Error closing session {} after open failure", definition, e);
            }
        }
    }

    @Override
    public String toString() {
        return definition;
    }
}
