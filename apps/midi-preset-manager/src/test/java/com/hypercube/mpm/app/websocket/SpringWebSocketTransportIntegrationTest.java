package com.hypercube.mpm.app.websocket;

import com.hypercube.mpm.api.RemoteControlApiService;
import com.hypercube.mpm.api.RemoteControlWebConfig;
import com.hypercube.mpm.api.RemoteWebSocketConfig;
import com.hypercube.mpm.app.RemoteAccessService;
import com.hypercube.mpm.config.RemoteAccessSettingsService;
import com.hypercube.workshop.midiworkshop.api.CustomMidiEvent;
import com.hypercube.workshop.midiworkshop.api.MidiPortsManager;
import com.hypercube.workshop.midiworkshop.api.ports.local.out.MidiOutPort;
import com.hypercube.workshop.midiworkshop.api.ports.remote.client.NetworkClientCredentials;
import com.hypercube.workshop.midiworkshop.api.ports.remote.client.NetworkMidiOutPort;
import com.hypercube.workshop.midiworkshop.api.ports.remote.client.transport.RemoteTransportMode;
import com.hypercube.workshop.midiworkshop.api.ports.remote.client.transport.RemoteTransportRegistry;
import com.hypercube.workshop.midiworkshop.api.ports.remote.client.transport.WebSocketSessionQuery;
import com.hypercube.workshop.midiworkshop.api.ports.remote.msg.SessionConfigNetworkMessage;
import com.hypercube.workshop.midiworkshop.api.ports.remote.server.NetworkServer;
import com.hypercube.workshop.midiworkshop.api.ports.remote.server.NetworkServerConfig;
import com.hypercube.workshop.midiworkshop.api.ports.remote.server.WebSocketNetworkServer;
import com.hypercube.workshop.midiworkshop.api.sysex.library.MidiDeviceLibrary;
import com.hypercube.workshop.midiworkshop.api.sysex.library.device.MidiDeviceDefinition;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;

import javax.sound.midi.ShortMessage;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * End-to-end test of the Spring WebSocket adapter: one WebSocket carries two synthesizer
 * sessions through the embedded Tomcat, and closing one session keeps the other alive.
 */
class SpringWebSocketTransportIntegrationTest {
    private static final String PASSWORD = "secret";
    private static final String SESSION = "phonic-garden";

    private AnnotationConfigApplicationContext context;
    private RemoteControlApiService api;
    private NetworkServer networkServer;
    private WebSocketNetworkServer wsServer;
    private final List<CustomMidiEvent> mininovaEvents = new CopyOnWriteArrayList<>();
    private final List<CustomMidiEvent> summitEvents = new CopyOnWriteArrayList<>();
    private int wsPort;

    @BeforeEach
    void setUp() throws Exception {
        RemoteTransportRegistry.reset();
        NetworkClientCredentials.clear();
        MidiDeviceDefinition mininova = new MidiDeviceDefinition();
        mininova.setDeviceName("Mininova");
        mininova.setOutputMidiDevice("Mininova OUT");
        MidiDeviceDefinition summit = new MidiDeviceDefinition();
        summit.setDeviceName("Summit");
        summit.setOutputMidiDevice("Summit OUT");

        MidiDeviceLibrary library = mock(MidiDeviceLibrary.class);
        when(library.getDevices()).thenReturn(Map.of("Mininova", mininova, "Summit", summit));
        when(library.getDeviceByNetworkId(mininova.getDeviceNetworkId())).thenReturn(mininova);
        when(library.getDeviceByNetworkId(summit.getDeviceNetworkId())).thenReturn(summit);

        MidiPortsManager portsManager = mock(MidiPortsManager.class);
        when(portsManager.getInput(anyString())).thenReturn(Optional.empty());
        MidiOutPort mininovaOut = recordingPort(mininovaEvents);
        MidiOutPort summitOut = recordingPort(summitEvents);
        when(portsManager.getOutput("Mininova OUT")).thenReturn(Optional.of(mininovaOut));
        when(portsManager.getOutput("Summit OUT")).thenReturn(Optional.of(summitOut));

        networkServer = new NetworkServer(new NetworkServerConfig(library, portsManager), PASSWORD);
        networkServer.setPassword(PASSWORD);
        networkServer.setSessionName(SESSION);
        networkServer.start(0);

        context = new AnnotationConfigApplicationContext();
        context.registerBean(NetworkServer.class, () -> networkServer);
        context.registerBean(RemoteAccessService.class, () -> mock(RemoteAccessService.class));
        context.registerBean(RemoteAccessSettingsService.class, () -> mock(RemoteAccessSettingsService.class));
        context.register(SpringMpmWebSocketHandler.class, SpringWebSocketServerAdapter.class,
                MpmWebSocketHub.class, SpringWebSocketClientFactory.class, RemoteWebSocketConfig.class);
        context.refresh();
        wsServer = context.getBean(WebSocketNetworkServer.class);

        api = new RemoteControlApiService(mock(RemoteAccessSettingsService.class), context);
        wsPort = api.start(0, "127.0.0.1");
        wsServer.start(wsPort);
        RemoteTransportRegistry.configure(RemoteTransportMode.WEBSOCKET,
                context.getBean(SpringWebSocketClientFactory.class), "/mpm", false);
    }

    @AfterEach
    void tearDown() {
        RemoteTransportRegistry.reset();
        NetworkClientCredentials.clear();
        if (wsServer != null) {
            wsServer.stop();
        }
        if (api != null) {
            api.stop();
        }
        if (networkServer != null) {
            networkServer.stop();
        }
        if (context != null) {
            context.close();
        }
    }

    private MidiOutPort recordingPort(List<CustomMidiEvent> events) {
        MidiOutPort port = mock(MidiOutPort.class);
        when(port.isOpen()).thenReturn(true);
        doAnswer(invocation -> {
            events.add(invocation.getArgument(0));
            return null;
        }).when(port)
                .send(any(CustomMidiEvent.class));
        return port;
    }

    private String definition(String device) {
        return NetworkMidiOutPort.remoteDefinition("127.0.0.1", wsPort, device);
    }

    @Test
    void twoSynthsShareOneWebSocketAndCloseIndependently() throws Exception {
        NetworkMidiOutPort mininova = new NetworkMidiOutPort(definition("Mininova"), PASSWORD);
        NetworkMidiOutPort summit = new NetworkMidiOutPort(definition("Summit"), PASSWORD);
        mininova.open();
        summit.open();
        try {
            await(() -> networkServer.getSessions()
                    .size() == 2, 3000);
            assertEquals(2, networkServer.getSessions()
                    .size());

            mininova.send(new ShortMessage(ShortMessage.NOTE_ON, 0, 60, 100), -1);
            summit.send(new ShortMessage(ShortMessage.NOTE_ON, 1, 64, 100), -1);
            await(() -> mininovaEvents.size() == 1 && summitEvents.size() == 1, 3000);
            assertEquals(1, mininovaEvents.size());
            assertEquals(1, summitEvents.size());
            assertEquals(60, ((ShortMessage) mininovaEvents.getFirst()
                    .getMessage()).getData1());
            assertEquals(64, ((ShortMessage) summitEvents.getFirst()
                    .getMessage()).getData1());

            mininova.close();
            await(() -> networkServer.getSessions()
                    .size() == 1, 3000);
            assertEquals(1, networkServer.getSessions()
                    .size());

            summit.send(new ShortMessage(ShortMessage.NOTE_OFF, 1, 64, 0), -1);
            await(() -> summitEvents.size() == 2, 3000);
            assertEquals(2, summitEvents.size());
        } finally {
            mininova.close();
            summit.close();
        }
        await(() -> networkServer.getSessions()
                .isEmpty(), 3000);
        assertTrue(networkServer.getSessions()
                .isEmpty());
        assertFalse(mininova.isOpen());
        assertFalse(summit.isOpen());
    }

    @Test
    void reconnectsAndReopensEveryMultiplexedSessionAfterTheWebSocketEndpointRestarts() throws Exception {
        NetworkMidiOutPort mininova = new NetworkMidiOutPort(definition("Mininova"), PASSWORD);
        NetworkMidiOutPort summit = new NetworkMidiOutPort(definition("Summit"), PASSWORD);
        mininova.open();
        summit.open();
        try {
            await(() -> networkServer.getSessions()
                    .size() == 2, 3000);
            assertEquals(2, networkServer.getSessions()
                    .size());

            wsServer.stop();
            await(() -> networkServer.getSessions()
                    .isEmpty(), 3000);
            Thread.sleep(700);
            wsServer.start(wsPort);
            await(() -> networkServer.getSessions()
                    .size() == 2, 5000);
            assertEquals(2, networkServer.getSessions()
                    .size());

            mininova.send(new ShortMessage(ShortMessage.NOTE_ON, 0, 61, 100), -1);
            summit.send(new ShortMessage(ShortMessage.NOTE_ON, 1, 65, 100), -1);
            await(() -> mininovaEvents.size() == 1 && summitEvents.size() == 1, 3000);
            assertEquals(1, mininovaEvents.size());
            assertEquals(1, summitEvents.size());
        } finally {
            mininova.close();
            summit.close();
        }
    }

    @Test
    void stoppingTheNetworkServerGracefullyClosesEveryWebSocketSession() throws Exception {
        NetworkMidiOutPort mininova = new NetworkMidiOutPort(definition("Mininova"), PASSWORD);
        NetworkMidiOutPort summit = new NetworkMidiOutPort(definition("Summit"), PASSWORD);
        mininova.open();
        summit.open();
        try {
            await(() -> networkServer.getSessions()
                    .size() == 2, 3000);
            networkServer.stop();
            await(() -> !mininova.isOpen() && !summit.isOpen(), 3000);
            assertFalse(mininova.isOpen());
            assertFalse(summit.isOpen());
            assertTrue(networkServer.getSessions()
                    .isEmpty());
        } finally {
            mininova.close();
            summit.close();
        }
    }

    @Test
    void sessionDiscoveryWorksOverWebSocket() {
        SessionConfigNetworkMessage response = WebSocketSessionQuery.query("127.0.0.1", wsPort, SESSION, PASSWORD);
        assertTrue(response.isOk());
        assertEquals(SESSION, response.getSessionName());
        assertEquals(List.of("Mininova", "Summit"), response.getDevices());
        assertNotNull(response);
    }

    private static void await(Check condition, long timeoutMs) throws InterruptedException {
        long deadline = System.currentTimeMillis() + timeoutMs;
        while (!condition.test() && System.currentTimeMillis() < deadline) {
            Thread.sleep(10);
        }
    }

    @FunctionalInterface
    private interface Check {
        boolean test();
    }
}
