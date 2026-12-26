package com.hypercube.mpm.api;

import com.hypercube.mpm.api.generated.model.ServerAccessMode;
import com.hypercube.mpm.api.generated.model.ServerStatus;
import com.hypercube.mpm.api.generated.model.StartServerRequest;
import com.hypercube.mpm.app.RemoteAccessService;
import com.hypercube.mpm.config.RemoteAccessSettings;
import com.hypercube.mpm.config.RemoteAccessSettingsService;
import com.hypercube.mpm.config.ServerSettings;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class RemoteControlApiControllerModeTest {
    @Test
    void startRequestModeIsAppliedToTheServerSettings() {
        RemoteAccessService remoteAccessService = mock(RemoteAccessService.class);
        RemoteAccessSettingsService settingsService = mock(RemoteAccessSettingsService.class);
        RemoteAccessSettings root = new RemoteAccessSettings();
        root.getServer()
                .setMode(com.hypercube.mpm.config.ServerAccessMode.DIRECT);
        when(settingsService.getSettings()).thenReturn(root);
        when(remoteAccessService.startScoped(any(), anyList())).thenReturn(new ServerStatus().running(true)
                .mode(ServerAccessMode.WEB_DIRECT));
        RemoteControlApiController controller = new RemoteControlApiController(remoteAccessService, settingsService);
        StartServerRequest request = new StartServerRequest().sessionName("phonic-garden")
                .password("secret")
                .mode(ServerAccessMode.WEB_DIRECT)
                .grantedSynths(List.of("Mininova"));

        controller.startServer(request);

        ArgumentCaptor<ServerSettings> captor = ArgumentCaptor.forClass(ServerSettings.class);
        verify(remoteAccessService).startScoped(captor.capture(), anyList());
        assertEquals(com.hypercube.mpm.config.ServerAccessMode.WEB_DIRECT, captor.getValue()
                .getMode());
        assertEquals("phonic-garden", captor.getValue()
                .getSessionName());
        assertEquals("secret", captor.getValue()
                .getPassword());
    }

    @Test
    void missingStartRequestModeKeepsTheSavedMode() {
        RemoteAccessService remoteAccessService = mock(RemoteAccessService.class);
        RemoteAccessSettingsService settingsService = mock(RemoteAccessSettingsService.class);
        RemoteAccessSettings root = new RemoteAccessSettings();
        root.getServer()
                .setMode(com.hypercube.mpm.config.ServerAccessMode.WEB);
        when(settingsService.getSettings()).thenReturn(root);
        when(remoteAccessService.startScoped(any(), anyList())).thenReturn(new ServerStatus());
        RemoteControlApiController controller = new RemoteControlApiController(remoteAccessService, settingsService);
        StartServerRequest request = new StartServerRequest().sessionName("phonic-garden")
                .password("secret")
                .grantedSynths(List.of("Mininova"));

        controller.startServer(request);

        ArgumentCaptor<ServerSettings> captor = ArgumentCaptor.forClass(ServerSettings.class);
        verify(remoteAccessService).startScoped(captor.capture(), anyList());
        assertEquals(com.hypercube.mpm.config.ServerAccessMode.WEB, captor.getValue()
                .getMode());
    }
}
