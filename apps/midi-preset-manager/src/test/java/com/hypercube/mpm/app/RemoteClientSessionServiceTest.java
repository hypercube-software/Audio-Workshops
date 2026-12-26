package com.hypercube.mpm.app;

import com.hypercube.mpm.config.ClientSettings;
import com.hypercube.mpm.config.ConfigurationService;
import com.hypercube.mpm.config.ProjectConfiguration;
import com.hypercube.workshop.midiworkshop.api.MidiPortsManager;
import com.hypercube.workshop.midiworkshop.api.ports.remote.client.NetworkClientCredentials;
import com.hypercube.workshop.midiworkshop.api.ports.remote.msg.SessionConfigNetworkMessage;
import com.hypercube.workshop.midiworkshop.api.ports.remote.msg.SessionConfigStatus;
import com.hypercube.workshop.midiworkshop.api.sysex.library.MidiDeviceLibrary;
import com.hypercube.workshop.midiworkshop.api.sysex.library.device.MidiDeviceDefinition;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class RemoteClientSessionServiceTest {
    private static final String HOST = "192.168.1.10";
    private static final int PORT = 10192;
    private static final String REMOTE_DEFINITION = HOST + ":" + PORT + ":Mininova";

    private MidiDeviceDefinition mininova;
    private ConfigurationService configurationService;
    private MidiPortsManager portsManager;
    private MidiDeviceLibrary library;
    private MidiPortsRefreshService refreshService;
    private NetworkSessionQueryClient queryClient;
    private RemoteClientSessionService service;

    @BeforeEach
    void setUp() {
        NetworkClientCredentials.clear();
        mininova = new MidiDeviceDefinition();
        mininova.setDeviceName("Mininova");
        mininova.setInputMidiDevice("Mininova IN");
        mininova.setOutputMidiDevice("Mininova OUT");
        mininova.setRemotePassword("local-secret");

        library = mock(MidiDeviceLibrary.class);
        when(library.getDevice("Mininova")).thenReturn(Optional.of(mininova));
        when(library.getDevice("Unknown")).thenReturn(Optional.empty());
        portsManager = mock(MidiPortsManager.class);
        ProjectConfiguration project = new ProjectConfiguration();
        project.setMidiDeviceLibrary(library);
        project.setMidiPortsManager(portsManager);
        configurationService = mock(ConfigurationService.class);
        when(configurationService.getProjectConfiguration()).thenReturn(project);
        refreshService = mock(MidiPortsRefreshService.class);
        queryClient = mock(NetworkSessionQueryClient.class);
        service = new RemoteClientSessionService(configurationService, refreshService, queryClient);
    }

    @AfterEach
    void tearDown() {
        NetworkClientCredentials.clear();
    }

    private ClientSettings clientSettings() {
        ClientSettings settings = new ClientSettings();
        settings.setMpmHost(HOST);
        settings.setMpmPort(PORT);
        settings.setSessionName("phonic-garden");
        settings.setPassword("secret");
        return settings;
    }

    @Test
    void connectsTheGrantedDevicesAndIgnoresTheirLocalMidiPorts() {
        when(queryClient.query(HOST, PORT, "phonic-garden", "secret"))
                .thenReturn(SessionConfigNetworkMessage.ok("phonic-garden", List.of("Mininova", "Unknown")));

        List<String> activated = service.connect(clientSettings());

        assertEquals(List.of("Mininova"), activated);
        assertTrue(service.isConnected());
        assertTrue(service.isRemoteDeviceLocked("Mininova"));
        assertFalse(service.isRemoteDeviceLocked("Unknown"));
        assertEquals(REMOTE_DEFINITION, mininova.getOutputMidiDevice());
        assertEquals(REMOTE_DEFINITION, mininova.getInputMidiDevice());
        assertEquals("secret", mininova.getRemotePassword());
        assertEquals("secret", NetworkClientCredentials.getPassword(REMOTE_DEFINITION));
        verify(refreshService, times(1)).refreshLibraryState();
    }

    @Test
    void disconnectRestoresTheOriginalLocalDefinitions() {
        when(queryClient.query(HOST, PORT, "phonic-garden", "secret"))
                .thenReturn(SessionConfigNetworkMessage.ok("phonic-garden", List.of("Mininova")));
        service.connect(clientSettings());

        service.disconnect();

        assertFalse(service.isConnected());
        assertFalse(service.isRemoteDeviceLocked("Mininova"));
        assertEquals("Mininova OUT", mininova.getOutputMidiDevice());
        assertEquals("Mininova IN", mininova.getInputMidiDevice());
        assertEquals("local-secret", mininova.getRemotePassword());
        assertNull(NetworkClientCredentials.getPassword(REMOTE_DEFINITION));
        verify(portsManager, times(2)).closeOutput(REMOTE_DEFINITION);
        verify(refreshService, times(2)).refreshLibraryState();
    }

    @Test
    void shutdownRestoresLocalDefinitionsWithoutRefreshingTheUi() {
        when(queryClient.query(HOST, PORT, "phonic-garden", "secret"))
                .thenReturn(SessionConfigNetworkMessage.ok("phonic-garden", List.of("Mininova")));
        service.connect(clientSettings());

        service.shutdown();

        assertFalse(service.isConnected());
        assertEquals("Mininova OUT", mininova.getOutputMidiDevice());
        assertEquals("Mininova IN", mininova.getInputMidiDevice());
        // Only the refresh performed by connect(), not a UI refresh during Spring shutdown
        verify(refreshService, times(1)).refreshLibraryState();
    }

    @Test
    void aServerGracefulCloseNotifiesListenersOnceForTheActiveSession() {
        when(queryClient.query(HOST, PORT, "phonic-garden", "secret"))
                .thenReturn(SessionConfigNetworkMessage.ok("phonic-garden", List.of("Mininova")));
        service.connect(clientSettings());
        AtomicInteger notifications = new AtomicInteger();
        service.addGracefulCloseListener(definition -> notifications.incrementAndGet());

        service.onNetworkSessionClosedByServer(HOST + ":" + PORT + ":AnotherDevice");
        assertEquals(0, notifications.get());

        service.onNetworkSessionClosedByServer(REMOTE_DEFINITION);
        service.onNetworkSessionClosedByServer(REMOTE_DEFINITION);
        assertEquals(1, notifications.get());
    }

    @Test
    void aRejectedSessionLeavesTheLocalDefinitionsUntouched() {
        when(queryClient.query(HOST, PORT, "phonic-garden", "bad"))
                .thenReturn(SessionConfigNetworkMessage.error(SessionConfigStatus.AUTHENTICATION_FAILED,
                        "phonic-garden", "Invalid password"));
        ClientSettings settings = clientSettings();
        settings.setPassword("bad");

        assertThrows(RemoteSessionException.class, () -> service.connect(settings));

        assertFalse(service.isConnected());
        assertEquals("Mininova OUT", mininova.getOutputMidiDevice());
        assertEquals("Mininova IN", mininova.getInputMidiDevice());
        assertEquals("local-secret", mininova.getRemotePassword());
        verify(refreshService, never()).refreshLibraryState();
    }

    @Test
    void appliesTheSonoBusEndpointAdvertisedByTheServerToTheRuntimeSettingsCopy() {
        when(queryClient.query(HOST, PORT, "phonic-garden", "secret"))
                .thenReturn(SessionConfigNetworkMessage.ok("phonic-garden", List.of("Mininova"),
                        "203.0.113.42:10999", com.hypercube.workshop.midiworkshop.api.ports.remote.msg.SonoBusMode.DIRECT));
        ClientSettings settings = clientSettings();

        service.connect(settings);

        assertEquals("203.0.113.42:10999", settings.getSonoBusServer());
        assertEquals("203.0.113.42:10999", settings.copy()
                .getSonoBusServer());
        assertEquals(com.hypercube.workshop.midiworkshop.api.ports.remote.msg.SonoBusMode.DIRECT,
                settings.getSonoBusConnectionMode());
        assertEquals(HOST, settings.getMpmHost());
    }

    @Test
    void directSonoBusModeWithoutAdvertisedEndpointFails() {
        when(queryClient.query(HOST, PORT, "phonic-garden", "secret"))
                .thenReturn(SessionConfigNetworkMessage.ok("phonic-garden", List.of("Mininova"), "",
                        com.hypercube.workshop.midiworkshop.api.ports.remote.msg.SonoBusMode.DIRECT));
        ClientSettings settings = clientSettings();

        assertThrows(RemoteSessionException.class, () -> service.connect(settings));
        assertFalse(service.isConnected());
    }

    @Test
    void leavesSonoBusDisabledWhenTheServerAnnouncesNoSonoBus() {
        when(queryClient.query(HOST, PORT, "phonic-garden", "secret"))
                .thenReturn(SessionConfigNetworkMessage.ok("phonic-garden", List.of("Mininova")));
        ClientSettings settings = clientSettings();

        service.connect(settings);

        assertTrue(settings.isSonoBusDisabled());
        assertEquals("", settings.getSonoBusServer());
    }

    @Test
    void connectingAgainDropsThePreviousRemoteSession() {
        when(queryClient.query(HOST, PORT, "phonic-garden", "secret"))
                .thenReturn(SessionConfigNetworkMessage.ok("phonic-garden", List.of("Mininova")));
        service.connect(clientSettings());
        when(queryClient.query(HOST, PORT, "phonic-garden", "secret"))
                .thenReturn(SessionConfigNetworkMessage.ok("phonic-garden", List.of()));

        List<String> activated = service.connect(clientSettings());

        assertTrue(activated.isEmpty());
        assertFalse(service.isConnected());
        assertEquals("Mininova OUT", mininova.getOutputMidiDevice());
        verify(refreshService, times(2)).refreshLibraryState();
    }
}
