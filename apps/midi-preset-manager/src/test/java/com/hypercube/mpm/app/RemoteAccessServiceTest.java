package com.hypercube.mpm.app;

import com.hypercube.mpm.config.ConfigurationService;
import com.hypercube.mpm.config.RemoteAccessSettings;
import com.hypercube.mpm.config.RemoteAccessSettingsService;
import com.hypercube.mpm.config.ServerSettings;
import com.hypercube.workshop.midiworkshop.api.sysex.library.MidiDeviceLibrary;
import com.hypercube.workshop.midiworkshop.api.sysex.library.device.MidiDeviceDefinition;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class RemoteAccessServiceTest {
    @Test
    void manualStartPersistsTheSettingsAndAllowsEverySynth() {
        RemoteAccessSettings root = new RemoteAccessSettings();
        ServerSettings settings = root.getServer();
        settings.setLaunchSonoBus(false);
        settings.setSessionName("session-1");
        RemoteAccessSettingsService settingsService = mockSettingsService(root);
        AtomicBoolean listening = new AtomicBoolean();
        NetworkServerService networkServerService = runningServerMock(listening);
        SonoBusService sonoBusService = mock(SonoBusService.class);
        MidiDeviceLibrary library = mockLibrary();

        RemoteAccessService service = new RemoteAccessService(networkServerService, sonoBusService, mock(RemoteClientSessionService.class),
                settingsService, mock(ConfigurationService.class), library);
        ServerSettings requested = settings.copy();
        requested.setMpmPort(10200);
        requested.setPassword("secret");

        var status = service.start(requested);

        verify(networkServerService).start(10200, "secret", "session-1", null);
        verify(sonoBusService, never()).start(any());
        assertTrue(status.getRunning());
        assertEquals(10200, status.getPort());
        assertTrue(status.getAuthenticationEnabled());
        assertEquals("session-1", status.getSessionName());
        assertEquals(com.hypercube.mpm.api.generated.model.ManagedSessionScope.ALL, status.getScope());
        assertNull(status.getGrantedSynths());
        assertEquals("session-1", root.getServer()
                .getSessionName());
        assertEquals("secret", root.getServer()
                .getPassword());
        assertTrue(service.isSessionActive());
        assertEquals(ManagedSessionScope.ALL, service.getSession()
                .scope());
    }

    @Test
    void scopedStartAppliesTheGrantedSynthList() {
        RemoteAccessSettings root = new RemoteAccessSettings();
        ServerSettings settings = root.getServer();
        settings.setLaunchSonoBus(false);
        settings.setSessionName("session-1");
        RemoteAccessSettingsService settingsService = mockSettingsService(root);
        AtomicBoolean listening = new AtomicBoolean();
        NetworkServerService networkServerService = runningServerMock(listening);
        SonoBusService sonoBusService = mock(SonoBusService.class);
        MidiDeviceLibrary library = mockLibrary();

        RemoteAccessService service = new RemoteAccessService(networkServerService, sonoBusService, mock(RemoteClientSessionService.class),
                settingsService, mock(ConfigurationService.class), library);
        ServerSettings requested = settings.copy();
        requested.setMpmPort(10200);
        requested.setPassword("secret");

        var status = service.startScoped(requested, List.of("Mininova"));

        verify(networkServerService).start(eq(10200), eq("secret"), eq("session-1"), eq(Set.of("Mininova")));
        assertEquals(com.hypercube.mpm.api.generated.model.ManagedSessionScope.GRANTED, status.getScope());
        assertEquals(List.of("Mininova"), status.getGrantedSynths());
        assertEquals(ManagedSessionScope.GRANTED, service.getSession()
                .scope());
        assertEquals(List.of("Mininova"), service.getSession()
                .grantedSynths());
    }

    @Test
    void scopedStartRejectsUnknownSynth() {
        ServerSettings settings = new ServerSettings();
        settings.setSessionName("session-1");
        RemoteAccessSettings root = new RemoteAccessSettings();
        root.setServer(settings);
        RemoteAccessSettingsService settingsService = mockSettingsService(root);
        MidiDeviceLibrary library = mock(MidiDeviceLibrary.class);
        when(library.isLoaded()).thenReturn(true);
        when(library.getDevices()).thenReturn(Map.of());

        RemoteAccessService service = new RemoteAccessService(mock(NetworkServerService.class),
                mock(SonoBusService.class), mock(RemoteClientSessionService.class), settingsService, mock(ConfigurationService.class), library);
        assertThrows(IllegalArgumentException.class, () -> service.startScoped(settings, List.of("Unknown")));
    }

    @Test
    void scopedStartRejectsAnEmptyGrantedSynthList() {
        RemoteAccessSettings root = new RemoteAccessSettings();
        root.getServer()
                .setSessionName("session-1");
        RemoteAccessService service = new RemoteAccessService(mock(NetworkServerService.class),
                mock(SonoBusService.class), mock(RemoteClientSessionService.class), mockSettingsService(root), mock(ConfigurationService.class),
                mockLibrary());
        assertThrows(IllegalArgumentException.class, () -> service.startScoped(root.getServer(), List.of()));
        assertThrows(IllegalArgumentException.class, () -> service.startScoped(root.getServer(), null));
    }

    @Test
    void startRejectsLocalConnectionServerInHeadlessMode() {
        ServerSettings settings = new ServerSettings();
        settings.setSessionName("phonic-garden");
        settings.setSonoBusServerMode(com.hypercube.mpm.config.SonoBusServerMode.PRIVATE);
        settings.setSonoBusHeadless(true);
        RemoteAccessSettings root = new RemoteAccessSettings();
        root.setServer(settings);
        RemoteAccessService service = new RemoteAccessService(mock(NetworkServerService.class),
                mock(SonoBusService.class), mock(RemoteClientSessionService.class), mockSettingsService(root), mock(ConfigurationService.class),
                mock(MidiDeviceLibrary.class));
        assertThrows(IllegalArgumentException.class, () -> service.start(settings));
    }

    @Test
    void startRejectsPrivateSonoBusModeWithoutServerHost() {
        ServerSettings settings = new ServerSettings();
        settings.setSessionName("phonic-garden");
        settings.setSonoBusServerMode(com.hypercube.mpm.config.SonoBusServerMode.PRIVATE);
        settings.setSonoBusHeadless(false);
        RemoteAccessSettings root = new RemoteAccessSettings();
        root.setServer(settings);
        RemoteAccessService service = new RemoteAccessService(mock(NetworkServerService.class),
                mock(SonoBusService.class), mock(RemoteClientSessionService.class), mockSettingsService(root), mock(ConfigurationService.class),
                mock(MidiDeviceLibrary.class));
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () -> service.start(settings));
        assertTrue(error.getMessage()
                .contains("MPM server host"));
    }

    @Test
    void startFailsWhenAClientSessionIsAlreadyRunning() {
        RemoteAccessSettings root = new RemoteAccessSettings();
        root.getServer()
                .setSessionName("phonic-garden");
        RemoteClientSessionService clientSession = mock(RemoteClientSessionService.class);
        when(clientSession.isConnected()).thenReturn(true);
        RemoteAccessService service = new RemoteAccessService(mock(NetworkServerService.class),
                mock(SonoBusService.class), clientSession, mockSettingsService(root),
                mock(ConfigurationService.class), mock(MidiDeviceLibrary.class));

        RemoteAccessConflictException error = assertThrows(RemoteAccessConflictException.class,
                () -> service.start(root.getServer()));

        assertTrue(error.getMessage()
                .contains("client session"));
    }

    @Test
    void startFailsWhenAVstClientSessionIsAlreadyRunning() {
        RemoteAccessSettings root = new RemoteAccessSettings();
        root.getServer()
                .setSessionName("phonic-garden");
        RemoteClientSessionService clientSession = mock(RemoteClientSessionService.class);
        when(clientSession.isConnected()).thenReturn(true);
        RemoteAccessService service = new RemoteAccessService(mock(NetworkServerService.class),
                mock(SonoBusService.class), clientSession, mockSettingsService(root),
                mock(ConfigurationService.class), mock(MidiDeviceLibrary.class));

        assertThrows(RemoteAccessConflictException.class, () -> service.start(root.getServer()));
    }

    @Test
    void startFailsWhenAlreadyRunning() {
        RemoteAccessSettings root = new RemoteAccessSettings();
        root.getServer()
                .setSessionName("phonic-garden");
        NetworkServerService networkServerService = mock(NetworkServerService.class);
        when(networkServerService.isListening()).thenReturn(true);
        RemoteAccessService service = new RemoteAccessService(networkServerService,
                mock(SonoBusService.class), mock(RemoteClientSessionService.class), mockSettingsService(root), mock(ConfigurationService.class),
                mock(MidiDeviceLibrary.class));
        assertThrows(RemoteAccessConflictException.class, () -> service.start(root.getServer()));
    }

    @Test
    void stopEndsTheManagedSession() {
        RemoteAccessSettings root = new RemoteAccessSettings();
        root.getServer()
                .setLaunchSonoBus(false);
        root.getServer()
                .setSessionName("phonic-garden");
        AtomicBoolean listening = new AtomicBoolean();
        NetworkServerService networkServerService = runningServerMock(listening);
        SonoBusService sonoBusService = mock(SonoBusService.class);
        RemoteAccessService service = new RemoteAccessService(networkServerService, sonoBusService, mock(RemoteClientSessionService.class),
                mockSettingsService(root), mock(ConfigurationService.class), mockLibrary());

        service.start(root.getServer()
                .copy());
        assertTrue(service.isSessionActive());

        var status = service.stop();

        verify(networkServerService).stop();
        verify(sonoBusService).stop();
        assertNull(service.getSession());
        assertEquals(false, status.getRunning());
        assertNull(status.getScope());
        assertNull(status.getGrantedSynths());
    }

    @Test
    void stopRemoteAccessWhenSonoBusServerExitsUnexpectedly() {
        RemoteAccessSettings root = new RemoteAccessSettings();
        root.getServer()
                .setLaunchSonoBus(false);
        root.getServer()
                .setSessionName("phonic-garden");
        AtomicBoolean listening = new AtomicBoolean();
        NetworkServerService networkServerService = runningServerMock(listening);
        SonoBusService sonoBusService = mock(SonoBusService.class);
        List<Consumer<Integer>> exitListeners = new ArrayList<>();
        doAnswer(invocation -> {
            exitListeners.add(invocation.getArgument(0));
            return null;
        }).when(sonoBusService)
                .addExitListener(any());
        RemoteAccessService service = new RemoteAccessService(networkServerService, sonoBusService, mock(RemoteClientSessionService.class),
                mockSettingsService(root), mock(ConfigurationService.class), mockLibrary());
        service.init();
        AtomicBoolean appNotified = new AtomicBoolean();
        service.addSonoBusExitListener(code -> appNotified.set(true));
        service.start(root.getServer()
                .copy());
        assertTrue(service.isSessionActive());

        exitListeners.forEach(listener -> listener.accept(-1073740940));

        assertNull(service.getSession());
        assertTrue(appNotified.get());
        verify(networkServerService).stop();
    }

    @Test
    void updatingSettingsDoesNotMutateTheRunningSession() {
        RemoteAccessSettings root = new RemoteAccessSettings();
        root.getServer()
                .setSessionName("phonic-garden");
        RemoteAccessSettingsService settingsService = mockSettingsService(root);
        NetworkServerService networkServerService = mock(NetworkServerService.class);
        SonoBusService sonoBusService = mock(SonoBusService.class);
        RemoteAccessService service = new RemoteAccessService(networkServerService, sonoBusService, mock(RemoteClientSessionService.class),
                settingsService, mock(ConfigurationService.class), mockLibrary());
        ServerSettings edited = root.getServer()
                .copy();
        edited.setSessionName("other-session");
        edited.setPassword("newpass");

        service.updateSettings(edited);

        assertEquals("other-session", root.getServer()
                .getSessionName());
        assertEquals("newpass", root.getServer()
                .getPassword());
        verify(networkServerService, never()).start(anyInt(), any(), any(), any());
        verify(networkServerService, never()).stop();
        verify(sonoBusService, never()).start(any());
        verify(sonoBusService, never()).stop();
        verify(sonoBusService, never()).restartIfRunning(any());
    }

    private NetworkServerService runningServerMock(AtomicBoolean listening) {
        NetworkServerService networkServerService = mock(NetworkServerService.class);
        when(networkServerService.isListening()).thenAnswer(invocation -> listening.get());
        when(networkServerService.isAuthenticationEnabled()).thenAnswer(invocation -> listening.get());
        doAnswer(invocation -> {
            listening.set(true);
            return null;
        }).when(networkServerService)
                .start(anyInt(), any(), any(), any());
        doAnswer(invocation -> {
            listening.set(false);
            return null;
        }).when(networkServerService)
                .stop();
        when(networkServerService.getPort()).thenAnswer(invocation -> listening.get() ? 10200 : 10192);
        return networkServerService;
    }

    private MidiDeviceLibrary mockLibrary() {
        MidiDeviceLibrary library = mock(MidiDeviceLibrary.class);
        MidiDeviceDefinition device = new MidiDeviceDefinition();
        device.setDeviceName("Mininova");
        when(library.isLoaded()).thenReturn(true);
        when(library.getDevices()).thenReturn(Map.of("Mininova", device));
        return library;
    }

    private RemoteAccessSettingsService mockSettingsService(RemoteAccessSettings root) {
        RemoteAccessSettingsService settingsService = mock(RemoteAccessSettingsService.class);
        when(settingsService.getSettings()).thenReturn(root);
        doAnswer(invocation -> null).when(settingsService)
                .save();
        doAnswer(invocation -> {
            java.util.function.Consumer<RemoteAccessSettings> mutation = invocation.getArgument(0);
            mutation.accept(root);
            return null;
        }).when(settingsService)
                .mutate(any());
        doAnswer(invocation -> {
            RemoteAccessSettings updated = invocation.getArgument(0);
            root.setServer(updated.getServer()
                    .copy());
            root.setClient(updated.getClient()
                    .copy());
            return null;
        }).when(settingsService)
                .update(any());
        return settingsService;
    }
}
