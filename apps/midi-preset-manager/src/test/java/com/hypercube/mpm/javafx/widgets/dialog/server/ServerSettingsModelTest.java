package com.hypercube.mpm.javafx.widgets.dialog.server;

import com.hypercube.mpm.config.ServerSettings;
import com.hypercube.mpm.config.SonoBusServerMode;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ServerSettingsModelTest {
    private static final String MPM_PORT = "10192";

    @Test
    void acceptsAValidDraftAndKeepsTheOtherSettings() {
        ServerSettings base = new ServerSettings();
        base.setSessionName("phonic-garden");
        base.setSonoBusExecutable("C:/SonoBus/SonoBus.exe");
        base.setSonoBusSetupFile("C:/asio.sonobus");

        ServerSettingsModel model = ServerSettingsModel.fromSettings(base);
        model.updateFromDraft("phonic-garden.serverpit.com", MPM_PORT, "motdepasse", "session-1", true, false, "MPM",
                "C:/SonoBus/SonoBus.exe", SonoBusServerMode.PRIVATE);

        assertFalse(model.isInvalid());
        var result = model.toSettings(base)
                .orElseThrow();
        assertEquals("phonic-garden.serverpit.com", result.getMpmHost());
        assertEquals(10192, result.getMpmPort());
        assertEquals(10193, result.getApiPort());
        assertEquals("motdepasse", result.getPassword());
        assertEquals("session-1", result.getSessionName());
        assertTrue(result.isLaunchSonoBus());
        assertFalse(result.isSonoBusHeadless());
        assertEquals(10194, result.getSonoBusUdpPort());
        assertEquals(SonoBusServerMode.PRIVATE, result.getSonoBusServerMode());
        assertEquals("phonic-garden.serverpit.com:10999", result.getSonoBusServer());
        assertEquals("C:/SonoBus/SonoBus.exe", result.getSonoBusExecutable());
        assertEquals("C:/asio.sonobus", result.getSonoBusSetupFile());
    }

    @Test
    void rejectsInvalidPortsAndKeepsTheLastValidValues() {
        ServerSettingsModel defaults = ServerSettingsModel.fromSettings(new ServerSettings());
        assertFalse(defaults.isInvalid());
        ServerSettingsModel model = ServerSettingsModel.fromSettings(new ServerSettings());
        model.updateFromDraft("", MPM_PORT, "", "session", true, true, "MPM", "", SonoBusServerMode.PUBLIC);
        assertFalse(model.isInvalid());

        model.updateFromDraft("", "70000", "", "session", true, true, "MPM", "", SonoBusServerMode.PUBLIC);
        assertTrue(model.isInvalid());
        assertEquals(10192, model.getMpmPort());

        model.updateFromDraft("", "65534", "", "session", true, true, "MPM", "", SonoBusServerMode.PUBLIC);
        assertTrue(model.isInvalid());
        assertEquals(10193, model.getApiPort());

        model.updateFromDraft("", MPM_PORT, "", "session", true, true, "MPM", "", SonoBusServerMode.PUBLIC);
        assertFalse(model.isInvalid());
        assertEquals(10194, model.getSonoBusUdpPort());
    }

    @Test
    void rejectsBlankSessionNamePrivateWithoutHostPrivateHeadlessAndInvalidUsername() {
        ServerSettingsModel model = ServerSettingsModel.fromSettings(new ServerSettings());
        model.updateFromDraft("", MPM_PORT, "", "  ", false, false, "MPM", "", SonoBusServerMode.PUBLIC);
        assertTrue(model.isInvalid());
        assertTrue(model.getErrorMessage()
                .contains("session name"));

        model.updateFromDraft("", MPM_PORT, "", "phonic-garden", true, true, "MPM", "", SonoBusServerMode.PRIVATE);
        assertTrue(model.isInvalid());
        assertTrue(model.getErrorMessage()
                .contains("non-headless"));

        model.updateFromDraft("", MPM_PORT, "", "phonic-garden", true, false, "MPM", "", SonoBusServerMode.PRIVATE);
        assertTrue(model.isInvalid());
        assertTrue(model.getErrorMessage()
                .contains("server host"));

        model.updateFromDraft("phonic-garden.serverpit.com", MPM_PORT, "", "phonic-garden", true, false, "MPM", "",
                SonoBusServerMode.PRIVATE);
        assertFalse(model.isInvalid());

        model.updateFromDraft("", MPM_PORT, "", "phonic-garden", true, true, "MPM", "", SonoBusServerMode.PUBLIC);
        assertFalse(model.isInvalid());

        model.updateFromDraft("", MPM_PORT, "", "phonic-garden", false, false, " ", "", SonoBusServerMode.PUBLIC);
        assertTrue(model.isInvalid());
        assertTrue(model.getErrorMessage()
                .contains("user name"));
    }
}
