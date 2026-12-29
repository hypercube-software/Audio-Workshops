package com.hypercube.workshop.midiworkshop.api.ports.remote.server;

import com.hypercube.workshop.midiworkshop.api.CustomMidiEvent;
import com.hypercube.workshop.midiworkshop.api.MidiPortsManager;
import com.hypercube.workshop.midiworkshop.api.ports.local.out.MidiOutPort;
import com.hypercube.workshop.midiworkshop.api.ports.remote.client.NetworkClientCredentials;
import com.hypercube.workshop.midiworkshop.api.ports.remote.client.NetworkMidiOutPort;
import com.hypercube.workshop.midiworkshop.api.ports.remote.client.NetworkPlayoutDelayListener;
import com.hypercube.workshop.midiworkshop.api.sysex.library.MidiDeviceLibrary;
import com.hypercube.workshop.midiworkshop.api.sysex.library.device.MidiDeviceDefinition;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import javax.sound.midi.ShortMessage;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.BooleanSupplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * End-to-end check of the direct transport: notes keep their relative timing through the server
 * scheduler and incoming MIDI clock F8 ticks are regenerated locally instead of being forwarded.
 */
class NetworkServerDirectTimingIntegrationTest {
    private static final String PASSWORD = "secret";
    private record PlayedEvent(int status, byte[] payload, long timeNanos) {
    }

    private NetworkServer server;
    private final List<PlayedEvent> played = new CopyOnWriteArrayList<>();

    @BeforeEach
    void setUp() throws Exception {
        NetworkClientCredentials.clear();
        MidiDeviceDefinition device = new MidiDeviceDefinition();
        device.setDeviceName("Direct-Synth");
        device.setOutputMidiDevice("Direct OUT");

        MidiDeviceLibrary library = mock(MidiDeviceLibrary.class);
        when(library.getDevices()).thenReturn(Map.of("Direct-Synth", device));
        when(library.getDeviceByNetworkId(device.getDeviceNetworkId())).thenReturn(device);

        MidiOutPort port = mock(MidiOutPort.class);
        when(port.isOpen()).thenReturn(true);
        doAnswer(invocation -> {
            CustomMidiEvent event = invocation.getArgument(0);
            played.add(new PlayedEvent(event.getMessage().getStatus(), event.getMessage().getMessage(), System.nanoTime()));
            return null;
        }).when(port)
                .send(any(CustomMidiEvent.class));

        MidiPortsManager portsManager = mock(MidiPortsManager.class);
        when(portsManager.getInput(anyString())).thenReturn(Optional.empty());
        when(portsManager.getOutput("Direct OUT")).thenReturn(Optional.of(port));

        server = new NetworkServer(new NetworkServerConfig(library, portsManager), PASSWORD);
        server.setPassword(PASSWORD);
        server.setPlayoutDelayMs(50);
        server.setMaxLatenessMs(500);
        server.start(0);
    }

    @AfterEach
    void tearDown() {
        NetworkClientCredentials.clear();
        if (server != null) {
            server.stop();
        }
    }

    @Test
    void preservesRelativeNoteTimingAndRegeneratesClock() throws Exception {
        String definition = NetworkMidiOutPort.remoteDefinition("127.0.0.1", server.getPort(), "Direct-Synth");
        NetworkMidiOutPort out = new NetworkMidiOutPort(definition, PASSWORD);
        out.open();
        try {
            await(() -> !server.getSessions().isEmpty(), 3000);

            long firstSend = System.nanoTime();
            out.send(new ShortMessage(ShortMessage.NOTE_ON, 0, 60, 100), -1);
            Thread.sleep(80);
            out.send(new ShortMessage(ShortMessage.NOTE_ON, 0, 64, 100), -1);
            await(() -> played.size() >= 2, 3000);

            List<PlayedEvent> notes = played.stream().filter(e -> (e.status() & 0xF0) == 0x90).toList();
            assertEquals(2, notes.size());
            long firstDelayMs = (notes.get(0).timeNanos() - firstSend) / 1_000_000L;
            assertTrue(firstDelayMs >= 40, "first event should wait for the playout delay, got " + firstDelayMs + " ms");
            long intervalMs = (notes.get(1).timeNanos() - notes.get(0).timeNanos()) / 1_000_000L;
            assertTrue(intervalMs >= 50 && intervalMs <= 160, "relative interval should stay near 80 ms, got " + intervalMs + " ms");

            long clockStart = System.nanoTime();
            for (int i = 0; i < 12; i++) {
                out.send(new ShortMessage(ShortMessage.TIMING_CLOCK), -1);
                Thread.sleep(10);
            }
            await(() -> played.stream().filter(e -> (e.status() & 0xFF) == 0xF8).count() >= 8, 3000);
            long ticks = played.stream().filter(e -> (e.status() & 0xFF) == 0xF8).count();
            assertTrue(ticks >= 8, "server should regenerate F8 ticks, got " + ticks);
            assertTrue(System.nanoTime() - clockStart < 3_000_000_000L);
        } finally {
            out.close();
        }
    }

    @Test
    void reportsTheMeasuredAutomaticPlayoutDelayThenTheSessionClose() throws Exception {
        server.setPlayoutDelayMs(NetworkServer.AUTO_PLAYOUT_DELAY_MS);
        List<Long> measuredSessions = new CopyOnWriteArrayList<>();
        List<Long> measuredDelays = new CopyOnWriteArrayList<>();
        List<Long> closed = new CopyOnWriteArrayList<>();
        server.addPlayoutDelayListener(new PlayoutDelayListener() {
            @Override
            public void onPlayoutDelayMeasured(long networkId, long delayMs) {
                measuredSessions.add(networkId);
                measuredDelays.add(delayMs);
            }

            @Override
            public void onSessionClosed(long networkId) {
                closed.add(networkId);
            }
        });
        String definition = NetworkMidiOutPort.remoteDefinition("127.0.0.1", server.getPort(), "Direct-Synth");
        List<Long> clientDelays = new CopyOnWriteArrayList<>();
        List<String> clientClosed = new CopyOnWriteArrayList<>();
        NetworkPlayoutDelayListener clientListener = new NetworkPlayoutDelayListener() {
            @Override
            public void onPlayoutDelay(String deviceDefinition, long delayMs) {
                if (definition.equals(deviceDefinition)) {
                    clientDelays.add(delayMs);
                }
            }

            @Override
            public void onSessionClosed(String deviceDefinition) {
                if (definition.equals(deviceDefinition)) {
                    clientClosed.add(deviceDefinition);
                }
            }
        };
        NetworkMidiOutPort.addPlayoutDelayListener(clientListener);
        NetworkMidiOutPort out = new NetworkMidiOutPort(definition, PASSWORD);
        try {
            out.open();
            await(() -> !measuredSessions.isEmpty(), 3000);
            long delayMs = measuredDelays.getFirst();
            assertTrue(delayMs >= 20 && delayMs <= 300, "unexpected automatic playout delay " + delayMs + " ms");
            assertTrue(closed.isEmpty());
            await(() -> !clientDelays.isEmpty(), 3000);
            assertEquals(List.of(delayMs), clientDelays);
        } finally {
            out.close();
            NetworkMidiOutPort.removePlayoutDelayListener(clientListener);
        }
        await(() -> !closed.isEmpty(), 3000);
        assertEquals(List.of(measuredSessions.getFirst()), closed);
        await(() -> !clientClosed.isEmpty(), 3000);
    }

    @Test
    void sendsTheFixedPlayoutDelayToTheClientOnSessionOpen() throws Exception {
        String definition = NetworkMidiOutPort.remoteDefinition("127.0.0.1", server.getPort(), "Direct-Synth");
        List<Long> clientDelays = new CopyOnWriteArrayList<>();
        NetworkPlayoutDelayListener clientListener = new NetworkPlayoutDelayListener() {
            @Override
            public void onPlayoutDelay(String deviceDefinition, long delayMs) {
                if (definition.equals(deviceDefinition)) {
                    clientDelays.add(delayMs);
                }
            }

            @Override
            public void onSessionClosed(String deviceDefinition) {
            }
        };
        NetworkMidiOutPort.addPlayoutDelayListener(clientListener);
        NetworkMidiOutPort out = new NetworkMidiOutPort(definition, PASSWORD);
        try {
            out.open();
            await(() -> !clientDelays.isEmpty(), 3000);
            assertEquals(List.of(50L), clientDelays);
        } finally {
            out.close();
            NetworkMidiOutPort.removePlayoutDelayListener(clientListener);
        }
    }

    private static void await(BooleanSupplier condition, long timeoutMs) throws InterruptedException {
        long deadline = System.currentTimeMillis() + timeoutMs;
        while (!condition.getAsBoolean() && System.currentTimeMillis() < deadline) {
            Thread.sleep(10);
        }
        assertTrue(condition.getAsBoolean());
    }
}
