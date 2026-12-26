package com.hypercube.mpm.javafx.widgets.dialog.server;

import com.hypercube.mpm.config.ServerAccessMode;
import com.hypercube.mpm.config.ServerSettings;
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
                "C:/SonoBus/SonoBus.exe", "", ServerAccessMode.DIRECT);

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
        assertEquals(ServerAccessMode.DIRECT, result.getMode());
        assertEquals("phonic-garden.serverpit.com:10999", result.getSonoBusServer());
        assertEquals("C:/SonoBus/SonoBus.exe", result.getSonoBusExecutable());
        assertEquals("C:/asio.sonobus", result.getSonoBusSetupFile());
    }

    @Test
    void rejectsInvalidPortsAndKeepsTheLastValidValues() {
        ServerSettingsModel model = ServerSettingsModel.fromSettings(new ServerSettings());
        model.updateFromDraft("studio.example.com", MPM_PORT, "", "session", false, true, "MPM", "", "",
                ServerAccessMode.DIRECT);
        assertFalse(model.isInvalid());

        model.updateFromDraft("studio.example.com", "70000", "", "session", false, true, "MPM", "", "",
                ServerAccessMode.DIRECT);
        assertTrue(model.isInvalid());
        assertEquals(10192, model.getMpmPort());

        model.updateFromDraft("studio.example.com", "65534", "", "session", false, true, "MPM", "", "",
                ServerAccessMode.DIRECT);
        assertTrue(model.isInvalid());
        assertEquals(10193, model.getApiPort());

        model.updateFromDraft("studio.example.com", MPM_PORT, "", "session", false, true, "MPM", "", "",
                ServerAccessMode.DIRECT);
        assertFalse(model.isInvalid());
        assertEquals(10194, model.getSonoBusUdpPort());
    }

    @Test
    void validatesModeSpecificHostAndHeadlessRules() {
        ServerSettingsModel model = ServerSettingsModel.fromSettings(new ServerSettings());
        model.updateFromDraft("", MPM_PORT, "", "  ", false, false, "MPM", "", "", ServerAccessMode.DIRECT);
        assertTrue(model.isInvalid());
        assertTrue(model.getErrorMessage()
                .contains("session name"));

        model.updateFromDraft("", MPM_PORT, "", "phonic-garden", true, true, "MPM", "", "", ServerAccessMode.WEB);
        assertTrue(model.isInvalid());
        assertTrue(model.getErrorMessage()
                .contains("non-headless"));

        model.updateFromDraft("", MPM_PORT, "", "phonic-garden", true, false, "MPM", "", "", ServerAccessMode.DIRECT);
        assertTrue(model.isInvalid());
        assertTrue(model.getErrorMessage()
                .contains("server host"));

        model.updateFromDraft("", MPM_PORT, "", "phonic-garden", true, false, "MPM", "", "",
                ServerAccessMode.WEB_DIRECT);
        assertFalse(model.isInvalid());
        assertEquals("public IPv4 (automatic):10999", model.getSonoBusServer());

        model.updateFromDraft("", MPM_PORT, "", "phonic-garden", true, false, "MPM", "", "203.0.113.42",
                ServerAccessMode.WEB_DIRECT);
        assertFalse(model.isInvalid());
        assertEquals("203.0.113.42:10999", model.getSonoBusServer());

        model.updateFromDraft("", MPM_PORT, "", "phonic-garden", true, false, "MPM", "", "", ServerAccessMode.WEB);
        assertFalse(model.isInvalid());
        assertEquals("127.0.0.1:10999", model.getSonoBusServer());

        model.updateFromDraft("phonic-garden.serverpit.com", MPM_PORT, "", "phonic-garden", true, false, "MPM", "", "",
                ServerAccessMode.DIRECT);
        assertFalse(model.isInvalid());

        model.updateFromDraft("phonic-garden.serverpit.com", MPM_PORT, "", "phonic-garden", false, true, "MPM", "", "",
                ServerAccessMode.DIRECT);
        assertFalse(model.isInvalid());

        model.updateFromDraft("", MPM_PORT, "", "phonic-garden", false, false, " ", "", "", ServerAccessMode.WEB);
        assertTrue(model.isInvalid());
        assertTrue(model.getErrorMessage()
                .contains("user name"));
    }
}
