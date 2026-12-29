package com.hypercube.mpm.app;

import com.hypercube.mpm.config.ConfigurationService;
import com.hypercube.mpm.javafx.JavaFxTestSupport;
import com.hypercube.mpm.model.MainModel;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;

class RemoteClientSessionServiceDelayTest {
    @BeforeAll
    static void startJavaFX() throws Exception {
        JavaFxTestSupport.startToolkit();
    }

    @Test
    void displaysTheHighestServerDelayAmongActiveRemoteSessions() throws Exception {
        MainModel model = MainModel.getObservableInstance();
        String previousInfo = model.getPlayoutDelayInfo();
        try {
            JavaFxTestSupport.runOnFxThread(() -> {
                RemoteClientSessionService service = new RemoteClientSessionService(mock(ConfigurationService.class),
                        mock(MidiPortsRefreshService.class), mock(NetworkSessionQueryClient.class));

                service.onRemotePlayoutDelay("127.0.0.1:10192:Mininova", 72L);
                assertEquals("72 ms", model.getPlayoutDelayInfo());

                service.onRemotePlayoutDelay("127.0.0.1:10192:Summit", 130L);
                assertEquals("130 ms", model.getPlayoutDelayInfo());

                service.onRemotePlayoutDelay("127.0.0.1:10192:Summit", 90L);
                assertEquals("90 ms", model.getPlayoutDelayInfo());

                service.onRemoteSessionClosed("127.0.0.1:10192:Summit");
                assertEquals("72 ms", model.getPlayoutDelayInfo());

                service.onRemoteSessionClosed("127.0.0.1:10192:Mininova");
                assertEquals("", model.getPlayoutDelayInfo());
            });
        } finally {
            JavaFxTestSupport.runOnFxThread(() -> model.setPlayoutDelayInfo(previousInfo));
        }
    }
}
