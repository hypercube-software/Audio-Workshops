package com.hypercube.mpm.javafx.widgets.dialog.server;

import com.hypercube.mpm.config.ServerSettings;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ServerSettingsModelTest {
    private static final String MPM_PORT = "10192";
    private static final String API_PORT = "10193";
    private static final String UDP_PORT = "55207";

    @Test
    void acceptsAValidDraftAndKeepsTheOtherSettings() {
        ServerSettings base = new ServerSettings();
        base.setSessionName("phonic-garden");
        base.setSonoBusExecutable("C:/SonoBus/SonoBus.exe");
        base.setSonoBusSetupFile("C:/asio.sonobus");

        ServerSettingsModel model = ServerSettingsModel.fromSettings(base);
        model.updateFromDraft(MPM_PORT, API_PORT, "motdepasse", "session-1", true, false, UDP_PORT, "MPM", "aoo.sonobus.net:10998", "C:/SonoBus/SonoBus.exe");

        assertFalse(model.isInvalid());
        var result = model.toSettings(base)
                .orElseThrow();
        assertEquals(10192, result.getMpmPort());
        assertEquals(10193, result.getApiPort());
        assertEquals("motdepasse", result.getPassword());
        assertEquals("session-1", result.getSessionName());
        assertTrue(result.isLaunchSonoBus());
        assertFalse(result.isSonoBusHeadless());
        assertEquals(55207, result.getSonoBusUdpPort());
        assertEquals("C:/SonoBus/SonoBus.exe", result.getSonoBusExecutable());
        assertEquals("C:/asio.sonobus", result.getSonoBusSetupFile());
    }

    @Test
    void rejectsInvalidPortsAndKeepsTheLastValidValues() {
        ServerSettingsModel defaults = ServerSettingsModel.fromSettings(new ServerSettings());
        assertFalse(defaults.isInvalid());
        ServerSettingsModel model = ServerSettingsModel.fromSettings(new ServerSettings());
        model.updateFromDraft(MPM_PORT, API_PORT, "", "session", true, true, UDP_PORT, "MPM", "aoo.sonobus.net:10998", "");
        assertFalse(model.isInvalid());

        model.updateFromDraft("70000", API_PORT, "", "session", true, true, UDP_PORT, "MPM", "aoo.sonobus.net:10998", "");
        assertTrue(model.isInvalid());
        assertEquals(10192, model.getMpmPort());

        model.updateFromDraft(MPM_PORT, MPM_PORT, "", "session", true, true, UDP_PORT, "MPM", "aoo.sonobus.net:10998", "");
        assertTrue(model.isInvalid());
        assertEquals(10193, model.getApiPort());

        model.updateFromDraft(MPM_PORT, API_PORT, "", "session", true, true, MPM_PORT, "MPM", "aoo.sonobus.net:10998", "");
        assertTrue(model.isInvalid());
        assertEquals(55207, model.getSonoBusUdpPort());
    }

    @Test
    void rejectsBlankSessionNameLocalHeadlessAndInvalidServer() {
        ServerSettingsModel model = ServerSettingsModel.fromSettings(new ServerSettings());
        model.updateFromDraft(MPM_PORT, API_PORT, "", "  ", false, false, UDP_PORT, "MPM", "aoo.sonobus.net:10998", "");
        assertTrue(model.isInvalid());
        assertTrue(model.getErrorMessage()
                .contains("session name"));

        model.updateFromDraft(MPM_PORT, API_PORT, "", "phonic-garden", true, true, UDP_PORT, "MPM", "127.0.0.1:10999", "");
        assertTrue(model.isInvalid());
        assertTrue(model.getErrorMessage()
                .contains("non-headless"));

        model.updateFromDraft(MPM_PORT, API_PORT, "", "phonic-garden", true, false, UDP_PORT, "MPM", "host:70000", "");
        assertTrue(model.isInvalid());
        assertTrue(model.getErrorMessage()
                .contains("connection server"));
    }
}
