package com.hypercube.mpm.sonobus.tunnel.aoo;

import com.hypercube.mpm.sonobus.tunnel.protocol.OscAooCodec;
import com.hypercube.mpm.sonobus.tunnel.protocol.PeerJoinMessage;
import com.hypercube.mpm.sonobus.tunnel.protocol.PeerLeaveMessage;
import com.hypercube.mpm.sonobus.tunnel.protocol.SlipCodec;
import lombok.extern.slf4j.Slf4j;

import java.io.ByteArrayOutputStream;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Streaming rewriter for the SLIP-framed OSC stream sent by the AOO server to a SonoBus client.
 * <p>
 * When the server announces a group member ({@code /aoo/client/peer/join}), the peer's public and
 * local addresses are replaced by a local UDP relay port ({@code rewriteHost:peerPort}). The
 * actual audio/chat peer traffic then flows through that relay port and through the WebSocket
 * tunnel instead of trying to reach the other SonoBus directly.
 * <p>
 * Every other byte is forwarded untouched. Chunks may split SLIP packets anywhere.
 */
@Slf4j
public class AooPeerJoinRewriter {
    private final String rewriteHost;
    private final OscAooCodec oscCodec;
    private final PeerBindingHandler bindingHandler;

    /** group + NUL + user -> local UDP relay port. */
    private final Map<String, Integer> peerPorts = new HashMap<>();

    private final ByteArrayOutputStream rawPacket = new ByteArrayOutputStream();
    private final ByteArrayOutputStream decodedPacket = new ByteArrayOutputStream();
    private boolean inPacket;
    private boolean escaped;
    private boolean malformed;

    public AooPeerJoinRewriter(String rewriteHost, OscAooCodec oscCodec, PeerBindingHandler bindingHandler) {
        this.rewriteHost = rewriteHost;
        this.oscCodec = oscCodec;
        this.bindingHandler = bindingHandler;
    }

    /**
     * Consumes raw bytes coming from the tunnel and returns the bytes to write to SonoBus.
     */
    public synchronized byte[] rewrite(byte[] chunk) {
        ByteArrayOutputStream out = new ByteArrayOutputStream(chunk.length + 16);
        for (byte value : chunk) {
            int b = value & 0xFF;
            if (!inPacket) {
                if (b == SlipCodec.END) {
                    // Delimiter between packets, keep it as is.
                    out.write(b);
                    continue;
                }
                inPacket = true;
                escaped = false;
                malformed = false;
                rawPacket.reset();
                decodedPacket.reset();
            }
            consume(b, out);
        }
        return out.toByteArray();
    }

    /**
     * Flushes a trailing incomplete packet verbatim when the stream ends.
     */
    public synchronized byte[] flush() {
        if (!inPacket) {
            return new byte[0];
        }
        byte[] remaining = rawPacket.toByteArray();
        resetPacket();
        return remaining;
    }

    private void consume(int b, ByteArrayOutputStream out) {
        rawPacket.write(b);

        if (escaped) {
            escaped = false;
            if (b == SlipCodec.ESC_END) {
                decodedPacket.write(SlipCodec.END);
            } else if (b == SlipCodec.ESC_ESC) {
                decodedPacket.write(SlipCodec.ESC);
            } else if (b == SlipCodec.END) {
                // Incomplete escape sequence right before END: keep the raw bytes.
                malformed = true;
                finishPacket(out);
            } else {
                decodedPacket.write(b);
            }
            return;
        }

        if (b == SlipCodec.ESC) {
            escaped = true;
            return;
        }
        if (b == SlipCodec.END) {
            finishPacket(out);
            return;
        }
        decodedPacket.write(b);
    }

    private void finishPacket(ByteArrayOutputStream out) {
        byte[] raw = rawPacket.toByteArray();
        byte[] osc = decodedPacket.size() == 0 ? null : decodedPacket.toByteArray();
        boolean wasMalformed = malformed;
        resetPacket();

        if (wasMalformed || osc == null) {
            out.writeBytes(raw);
            return;
        }

        Optional<PeerJoinMessage> join = oscCodec.parsePeerJoin(osc);
        if (join.isPresent()) {
            if (!rewritePeerJoin(join.get(), out)) {
                out.writeBytes(raw);
            }
            return;
        }
        Optional<PeerLeaveMessage> leave = oscCodec.parsePeerLeave(osc);
        if (leave.isPresent()) {
            releasePeer(leave.get());
        }
        out.writeBytes(raw);
    }

    private boolean rewritePeerJoin(PeerJoinMessage original, ByteArrayOutputStream out) {
        String key = key(original.getGroup(), original.getUser());
        try {
            Integer port = peerPorts.get(key);
            if (port == null) {
                port = bindingHandler.bindPeer(original.getGroup(), original.getUser(),
                        original.getPublicHost(), original.getPublicPort(),
                        original.getLocalHost(), original.getLocalPort());
                if (port == null || port <= 0 || port > 65535) {
                    throw new IllegalStateException("Invalid local peer port: " + port);
                }
                peerPorts.put(key, port);
            }
            PeerJoinMessage rewritten = new PeerJoinMessage(
                    original.getGroup(), original.getUser(),
                    rewriteHost, port,
                    rewriteHost, port,
                    original.getToken());
            out.writeBytes(SlipCodec.encode(oscCodec.encodePeerJoin(rewritten)));
            log.info("Rewrote AOO PEER_JOIN for {}@{}: {}:{} / {}:{} -> {}:{}",
                    original.getUser(), original.getGroup(),
                    original.getPublicHost(), original.getPublicPort(),
                    original.getLocalHost(), original.getLocalPort(),
                    rewriteHost, port);
            return true;
        } catch (RuntimeException e) {
            log.warn("Unable to create local peer relay for {}@{}: {} - forwarding original PEER_JOIN",
                    original.getUser(), original.getGroup(), e.getMessage());
            return false;
        }
    }

    private void releasePeer(PeerLeaveMessage leave) {
        Integer port = peerPorts.remove(key(leave.getGroup(), leave.getUser()));
        if (port != null) {
            try {
                bindingHandler.unbindPeer(port);
            } catch (RuntimeException e) {
                log.warn("Unable to release local peer relay port {}: {}", port, e.getMessage());
            }
            log.info("Released local peer relay port {} for {}@{}", port, leave.getUser(), leave.getGroup());
        }
    }

    private static String key(String group, String user) {
        return group + '\u0000' + user;
    }

    private void resetPacket() {
        inPacket = false;
        escaped = false;
        malformed = false;
        rawPacket.reset();
        decodedPacket.reset();
    }
}
