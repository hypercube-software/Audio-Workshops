package com.hypercube.mpm.app;

import com.hypercube.mpm.config.ConfigurationService;
import com.hypercube.mpm.config.RemoteAccessSettings;
import com.hypercube.mpm.config.RemoteAccessSettingsService;
import com.hypercube.mpm.config.ServerSettings;
import com.hypercube.mpm.javafx.JavaFxTestSupport;
import com.hypercube.mpm.model.MainModel;
import com.hypercube.workshop.midiworkshop.api.ports.remote.server.NetworkServer;
import com.hypercube.workshop.midiworkshop.api.ports.remote.server.PlayoutDelayListener;
import com.hypercube.workshop.midiworkshop.api.ports.remote.server.WebSocketNetworkServer;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class NetworkServerServiceTest {
    @BeforeAll
    static void startJavaFX() throws Exception {
        JavaFxTestSupport.startToolkit();
    }

    private record Fixture(NetworkServerService service, Consumer<Boolean> listeningListener,
                           PlayoutDelayListener delayListener, AtomicBoolean listening,
                           AtomicBoolean auto, AtomicLong fixedDelayMs) {
    }

    private Fixture createFixture() {
        NetworkServer networkServer = mock(NetworkServer.class);
        AtomicBoolean listening = new AtomicBoolean();
        AtomicBoolean auto = new AtomicBoolean(true);
        AtomicLong fixedDelayMs = new AtomicLong(NetworkServer.AUTO_PLAYOUT_DELAY_MS);
        when(networkServer.isListening()).thenAnswer(invocation -> listening.get());
        when(networkServer.isAutoPlayoutDelay()).thenAnswer(invocation -> auto.get());
        when(networkServer.getPlayoutDelayMs()).thenAnswer(invocation -> auto.get()
                ? NetworkServer.AUTO_PLAYOUT_DELAY_MS
                : fixedDelayMs.get());
        doAnswer(invocation -> {
            long delayMs = invocation.getArgument(0);
            auto.set(delayMs < 0L);
            fixedDelayMs.set(delayMs);
            return null;
        }).when(networkServer)
                .setPlayoutDelayMs(anyLong());

        RemoteAccessSettingsService settingsService = mock(RemoteAccessSettingsService.class);
        when(settingsService.getSettings()).thenReturn(new RemoteAccessSettings());
        NetworkServerService service = new NetworkServerService(networkServer, mock(WebSocketNetworkServer.class),
                mock(ConfigurationService.class), settingsService);
        service.init();

        @SuppressWarnings("unchecked")
        ArgumentCaptor<Consumer<Boolean>> listeningCaptor = ArgumentCaptor.forClass(Consumer.class);
        verify(networkServer).addListeningListener(listeningCaptor.capture());
        ArgumentCaptor<PlayoutDelayListener> delayCaptor = ArgumentCaptor.forClass(PlayoutDelayListener.class);
        verify(networkServer).addPlayoutDelayListener(delayCaptor.capture());
        return new Fixture(service, listeningCaptor.getValue(), delayCaptor.getValue(), listening, auto, fixedDelayMs);
    }

    @Test
    void displaysTheHighestMeasuredDelayAndClearsClosedSessions() throws Exception {
        MainModel model = MainModel.getObservableInstance();
        String previousInfo = model.getPlayoutDelayInfo();
        boolean previousListening = model.isServerListening();
        try {
            JavaFxTestSupport.runOnFxThread(() -> {
                Fixture fixture = createFixture();
                fixture.listening()
                        .set(true);
                fixture.listeningListener()
                        .accept(true);
                assertEquals("", model.getPlayoutDelayInfo());

                fixture.delayListener()
                        .onPlayoutDelayMeasured(1L, 72L);
                assertEquals("72 ms", model.getPlayoutDelayInfo());

                fixture.delayListener()
                        .onPlayoutDelayMeasured(2L, 130L);
                assertEquals("130 ms", model.getPlayoutDelayInfo());

                fixture.delayListener()
                        .onPlayoutDelayMeasured(1L, 90L);
                assertEquals("130 ms", model.getPlayoutDelayInfo());

                fixture.delayListener()
                        .onSessionClosed(2L);
                assertEquals("90 ms", model.getPlayoutDelayInfo());

                fixture.delayListener()
                        .onSessionClosed(1L);
                assertEquals("", model.getPlayoutDelayInfo());

                fixture.delayListener()
                        .onPlayoutDelayMeasured(3L, 55L);
                fixture.listening()
                        .set(false);
                fixture.listeningListener()
                        .accept(false);
                assertEquals("", model.getPlayoutDelayInfo());
                assertEquals(false, model.isServerListening());

                fixture.listening()
                        .set(true);
                fixture.listeningListener()
                        .accept(true);
                assertEquals("", model.getPlayoutDelayInfo());
            });
        } finally {
            JavaFxTestSupport.runOnFxThread(() -> {
                model.setPlayoutDelayInfo(previousInfo);
                model.setServerListening(previousListening);
            });
        }
    }

    @Test
    void displaysTheConfiguredFixedDelayAndHidesItInAutomaticMode() throws Exception {
        MainModel model = MainModel.getObservableInstance();
        String previousInfo = model.getPlayoutDelayInfo();
        boolean previousListening = model.isServerListening();
        try {
            JavaFxTestSupport.runOnFxThread(() -> {
                Fixture fixture = createFixture();
                ServerSettings settings = new ServerSettings();
                settings.setMidiPlayoutDelayMs(100L);
                fixture.service()
                        .configureTiming(settings);
                assertEquals("", model.getPlayoutDelayInfo());

                fixture.listening()
                        .set(true);
                fixture.listeningListener()
                        .accept(true);
                assertEquals("100 ms", model.getPlayoutDelayInfo());

                settings.setMidiPlayoutDelayMs(NetworkServer.AUTO_PLAYOUT_DELAY_MS);
                fixture.service()
                        .configureTiming(settings);
                assertEquals("", model.getPlayoutDelayInfo());
            });
        } finally {
            JavaFxTestSupport.runOnFxThread(() -> {
                model.setPlayoutDelayInfo(previousInfo);
                model.setServerListening(previousListening);
            });
        }
    }
}
