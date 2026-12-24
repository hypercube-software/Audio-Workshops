package com.hypercube.workshop.midiworkshop.api.ports.remote.client.transport;

import com.hypercube.workshop.midiworkshop.api.ports.remote.msg.NetWorkMessageOrigin;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Shared session registry of a client transport endpoint.
 */
@Slf4j
public abstract class AbstractMidiTransport implements MidiTransport {
    @Getter
    protected final String host;
    @Getter
    protected final int port;
    protected final Map<Long, AbstractMidiSession> sessions = new ConcurrentHashMap<>();

    protected AbstractMidiTransport(String host, int port) {
        this.host = host;
        this.port = port;
    }

    protected abstract NetWorkMessageOrigin origin();

    protected abstract AbstractMidiSession createSession(SessionParameters parameters, MidiSessionListener listener);

    protected abstract void onNoSessions();

    @Override
    public synchronized MidiSession openSession(SessionParameters parameters, MidiSessionListener listener) {
        AbstractMidiSession existing = sessions.remove(parameters.networkId());
        if (existing != null) {
            existing.close();
        }
        AbstractMidiSession session = createSession(parameters, listener);
        sessions.put(parameters.networkId(), session);
        try {
            session.open();
            return session;
        } catch (RuntimeException e) {
            sessions.remove(parameters.networkId(), session);
            session.closeQuietlyAfterOpenFailure();
            if (sessions.isEmpty()) {
                onNoSessions();
            }
            throw e;
        }
    }

    void removeSession(long networkId, AbstractMidiSession session) {
        synchronized (this) {
            if (!sessions.remove(networkId, session)) {
                return;
            }
            if (sessions.isEmpty()) {
                onNoSessions();
            }
        }
    }

    public synchronized boolean isEmpty() {
        return sessions.isEmpty();
    }

    public int size() {
        return sessions.size();
    }

    @Override
    public synchronized void close() {
        for (AbstractMidiSession session : Map.copyOf(sessions).values()) {
            session.close();
        }
        sessions.clear();
        onNoSessions();
    }

    protected String endpoint() {
        return host + ":" + port;
    }
}
