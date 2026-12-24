package com.hypercube.workshop.midiworkshop.api.ports.remote.client.transport;

import com.hypercube.workshop.midiworkshop.api.ports.remote.msg.NetWorkMessageOrigin;

/**
 * Historical direct transport: one TCP socket and one UDP socket per synthesizer session.
 */
public class RawTransport extends AbstractMidiTransport {
    public RawTransport(String host, int port) {
        super(host, port);
    }

    @Override
    protected NetWorkMessageOrigin origin() {
        return NetWorkMessageOrigin.BOTH;
    }

    @Override
    protected AbstractMidiSession createSession(SessionParameters parameters, MidiSessionListener listener) {
        return new RawSession(this, parameters, listener);
    }

    @Override
    protected void onNoSessions() {
        // Each RawSession owns its sockets; nothing to release at the transport level.
    }
}
