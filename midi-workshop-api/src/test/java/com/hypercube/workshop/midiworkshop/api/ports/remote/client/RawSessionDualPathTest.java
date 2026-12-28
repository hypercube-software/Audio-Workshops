package com.hypercube.workshop.midiworkshop.api.ports.remote.client;

import com.hypercube.workshop.midiworkshop.api.ports.remote.msg.MidiNetworkMessage;
import com.hypercube.workshop.midiworkshop.api.ports.remote.msg.NetWorkMessageOrigin;
import com.hypercube.workshop.midiworkshop.api.ports.remote.msg.NetworkMessage;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import javax.sound.midi.ShortMessage;
import javax.sound.midi.SysexMessage;
import java.io.Closeable;
import java.io.IOException;
import java.io.InputStream;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Verifies the direct transport sends every small event over both UDP and TCP, and falls back to
 * TCP only when the serialized frame does not fit in a UDP datagram.
 */
class RawSessionDualPathTest {
    private static final String PASSWORD = "secret";

    @BeforeEach
    void setUp() {
        NetworkClientCredentials.clear();
    }

    @AfterEach
    void tearDown() {
        NetworkClientCredentials.clear();
    }

    @Test
    void smallEventsUseBothUdpAndTcpAndLargeSysExUsesTcpOnly() throws Exception {
        try (DualServer server = new DualServer()) {
            String definition = NetworkMidiOutPort.remoteDefinition("127.0.0.1", server.port(), "Dual-Synth");
            NetworkMidiOutPort out = new NetworkMidiOutPort(definition, PASSWORD);
            out.open();
            try {
                out.send(new ShortMessage(ShortMessage.NOTE_ON, 0, 60, 100), -1);
                MidiNetworkMessage viaTcp = server.awaitTcpMidi(1);
                assertTrue(server.awaitUdpCount(1, 2000), "small event should also be sent over UDP");
                MidiNetworkMessage viaUdp = server.udpMessages().getFirst();
                assertEquals(viaTcp.getSequence(), viaUdp.getSequence());
                assertEquals(viaTcp.getTimestampTicks(), viaUdp.getTimestampTicks());
                assertEquals(0x90, viaUdp.getEvent().getMessage().getStatus());

                // A SysEx frame whose serialized size exceeds the 65507-byte UDP limit must use TCP only.
                byte[] sysex = new byte[65500];
                sysex[0] = (byte) 0xF0;
                sysex[sysex.length - 1] = (byte) 0xF7;
                Arrays.fill(sysex, 1, sysex.length - 1, (byte) 0x11);
                out.send(new SysexMessage(sysex, sysex.length), -1);
                MidiNetworkMessage largeViaTcp = server.awaitTcpMidi(2);
                assertEquals(0xF0, largeViaTcp.getEvent().getMessage().getStatus());
                assertEquals(sysex.length, largeViaTcp.getEvent().getMessage().getLength());

                int udpCount = server.udpMessages().size();
                Thread.sleep(300);
                assertEquals(udpCount, server.udpMessages().size(), "oversized frame must not be sent over UDP");
            } finally {
                out.close();
            }
        }
    }

    private static final class DualServer implements Closeable {
        private final ServerSocket tcp;
        private final DatagramSocket udp;
        private final List<MidiNetworkMessage> tcpMessages = new CopyOnWriteArrayList<>();
        private final List<MidiNetworkMessage> udpMessages = new CopyOnWriteArrayList<>();
        private final AtomicInteger tcpMidiCount = new AtomicInteger();
        private final CountDownLatch tcpAccepted = new CountDownLatch(1);
        private volatile Socket client;

        private DualServer() throws IOException {
            DatagramSocket udpSocket = null;
            ServerSocket tcpSocket = null;
            IOException lastError = null;
            for (int attempt = 0; attempt < 20 && udpSocket == null; attempt++) {
                DatagramSocket candidateUdp = null;
                ServerSocket candidateTcp = null;
                try {
                    // Bind UDP first so the OS picks a port outside UDP-excluded ranges.
                    candidateUdp = new DatagramSocket(null);
                    candidateUdp.setReuseAddress(true);
                    candidateUdp.bind(new InetSocketAddress("127.0.0.1", 0));
                    candidateTcp = new ServerSocket();
                    candidateTcp.setReuseAddress(true);
                    candidateTcp.bind(new InetSocketAddress("127.0.0.1", candidateUdp.getLocalPort()));
                    udpSocket = candidateUdp;
                    tcpSocket = candidateTcp;
                } catch (IOException e) {
                    lastError = e;
                    if (candidateTcp != null) {
                        candidateTcp.close();
                    }
                    if (candidateUdp != null) {
                        candidateUdp.close();
                    }
                }
            }
            if (udpSocket == null || tcpSocket == null) {
                throw lastError == null ? new IOException("No dual TCP+UDP port available") : lastError;
            }
            udp = udpSocket;
            tcp = tcpSocket;
            Thread acceptor = new Thread(this::serveTcp, "dual-server-tcp");
            acceptor.setDaemon(true);
            acceptor.start();
            Thread udpThread = new Thread(this::serveUdp, "dual-server-udp");
            udpThread.setDaemon(true);
            udpThread.start();
        }

        private int port() {
            return tcp.getLocalPort();
        }

        private void serveTcp() {
            try (Socket socket = tcp.accept()) {
                client = socket;
                tcpAccepted.countDown();
                InputStream in = socket.getInputStream();
                while (true) {
                    NetworkMessage msg = NetworkMessage.deserialize(NetWorkMessageOrigin.TCP, in);
                    if (msg instanceof MidiNetworkMessage midi) {
                        tcpMessages.add(midi);
                        tcpMidiCount.incrementAndGet();
                    }
                }
            } catch (IOException | RuntimeException ignored) {
                // Connection closed by the test.
            }
        }

        private void serveUdp() {
            byte[] buffer = new byte[65535];
            try (udp) {
                while (true) {
                    DatagramPacket packet = new DatagramPacket(buffer, buffer.length);
                    udp.receive(packet);
                    byte[] data = Arrays.copyOfRange(packet.getData(), packet.getOffset(),
                            packet.getOffset() + packet.getLength());
                    NetworkMessage msg = NetworkMessage.deserialize(NetWorkMessageOrigin.UDP, data);
                    if (msg instanceof MidiNetworkMessage midi) {
                        udpMessages.add(midi);
                    }
                }
            } catch (IOException | RuntimeException ignored) {
                // Socket closed by close().
            }
        }

        private MidiNetworkMessage awaitTcpMidi(int expected) throws InterruptedException {
            long deadline = System.currentTimeMillis() + 5000;
            while (tcpMidiCount.get() < expected && System.currentTimeMillis() < deadline) {
                Thread.sleep(5);
            }
            assertTrue(tcpMidiCount.get() >= expected, "expected " + expected + " TCP MIDI message(s), got " + tcpMidiCount.get());
            return tcpMessages.get(expected - 1);
        }

        private boolean awaitUdpCount(int expected, long timeoutMs) throws InterruptedException {
            long deadline = System.currentTimeMillis() + timeoutMs;
            while (udpMessages.size() < expected && System.currentTimeMillis() < deadline) {
                Thread.sleep(5);
            }
            return udpMessages.size() >= expected;
        }

        private List<MidiNetworkMessage> udpMessages() {
            return udpMessages;
        }

        @Override
        public void close() throws IOException {
            tcp.close();
            udp.close();
            Socket current = client;
            if (current != null) {
                current.close();
            }
        }
    }
}
