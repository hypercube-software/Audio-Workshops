package com.hypercube.workshop.midiworkshop.api.ports.remote.server;

/**
 * MIDI event accepted by a session and scheduled for dispatch at {@code targetNanos}.
 * <p>{@code targetNanos} is the local {@link System#nanoTime()} deadline computed from the
 * client timestamp, the session playout delay and the server clock anchor. {@code sequence}
 * preserves the client emission order for events with equal deadlines (chords, SysEx macros).</p>
 */
public record NetworkPacket(NetworkServerSession session, long targetNanos, long sequence, long timestampTicks, byte[] payload) {
}
