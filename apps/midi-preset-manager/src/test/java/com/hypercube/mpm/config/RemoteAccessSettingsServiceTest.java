package com.hypercube.mpm.config;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RemoteAccessSettingsServiceTest {
    @Test
    void persistsAndReloadsTheServerAndClientSections(@TempDir Path tempDir) throws Exception {
        String previous = System.getProperty(MpmDataFolder.PROPERTY_DATA_FOLDER);
        System.setProperty(MpmDataFolder.PROPERTY_DATA_FOLDER, tempDir.toString());
        try {
            RemoteAccessSettingsService first = new RemoteAccessSettingsService();
            RemoteAccessSettings settings = first.getSettings();
            assertEquals(10192, settings.getServer()
                    .getMpmPort());
            assertEquals(55207, settings.getServer()
                    .getSonoBusUdpPort());
            assertEquals(10193, settings.getServer()
                    .getApiPort());
            assertEquals("127.0.0.1:10999", settings.getServer()
                    .getSonoBusServer());
            assertFalse(settings.getServer()
                    .isSonoBusHeadless());
            assertEquals("", settings.getClient()
                    .getSonoBusServer());
            assertEquals(10192, settings.getClient()
                    .getMpmPort());
            assertEquals("aoo.sonobus.net:10998", settings.getClient()
                    .resolveSonoBusServer());

            RemoteAccessSettings updated = settings.copy();
            updated.getServer()
                    .setPassword("secret");
            updated.getServer()
                    .setSessionName("phonic-garden");
            updated.getServer()
                    .setSonoBusUdpPort(55444);
            updated.getClient()
                    .setMpmHost("192.168.1.10");
            updated.getClient()
                    .setMpmPort(10200);
            updated.getClient()
                    .setSessionName("phonic-garden");
            updated.getClient()
                    .setPassword("secret");
            updated.getClient()
                    .setSonoBusServer("192.168.1.10:10999");
            first.update(updated);

            Path file = MpmFolders.getRemoteAccessFile()
                    .toPath();
            assertEquals("networking", file.getParent()
                    .getFileName()
                    .toString());
            assertEquals("remote-access.yml", file.getFileName()
                    .toString());
            assertTrue(Files.isRegularFile(file));
            String yaml = Files.readString(file);
            assertTrue(yaml.contains("server:"), yaml);
            assertTrue(yaml.contains("client:"), yaml);
            assertTrue(yaml.contains("phonic-garden"), yaml);

            RemoteAccessSettingsService second = new RemoteAccessSettingsService();
            RemoteAccessSettings reloaded = second.getSettings();
            assertEquals("secret", reloaded.getServer()
                    .getPassword());
            assertEquals("phonic-garden", reloaded.getServer()
                    .getSessionName());
            assertEquals(55444, reloaded.getServer()
                    .getSonoBusUdpPort());
            assertTrue(reloaded.getServer()
                    .isLaunchSonoBus());
            assertEquals("192.168.1.10", reloaded.getClient()
                    .getMpmHost());
            assertEquals(10200, reloaded.getClient()
                    .getMpmPort());
            assertEquals("phonic-garden", reloaded.getClient()
                    .getSessionName());
            assertEquals("secret", reloaded.getClient()
                    .getPassword());
            assertEquals("192.168.1.10:10999", reloaded.getClient()
                    .getSonoBusServer());
        } finally {
            if (previous == null) {
                System.clearProperty(MpmDataFolder.PROPERTY_DATA_FOLDER);
            } else {
                System.setProperty(MpmDataFolder.PROPERTY_DATA_FOLDER, previous);
            }
        }
    }

    @Test
    void derivesTheEmbeddedSonoBusServerFromTheMpmHostWhenNotSet(@TempDir Path tempDir) throws Exception {
        String previous = System.getProperty(MpmDataFolder.PROPERTY_DATA_FOLDER);
        System.setProperty(MpmDataFolder.PROPERTY_DATA_FOLDER, tempDir.toString());
        try {
            ClientSettings client = new ClientSettings();
            client.setMpmHost("phonic.example.com");
            assertEquals("phonic.example.com:10999", client.resolveSonoBusServer());

            client.setSonoBusServer("aoo.sonobus.net:10998");
            assertEquals("aoo.sonobus.net:10998", client.resolveSonoBusServer());
        } finally {
            if (previous == null) {
                System.clearProperty(MpmDataFolder.PROPERTY_DATA_FOLDER);
            } else {
                System.setProperty(MpmDataFolder.PROPERTY_DATA_FOLDER, previous);
            }
        }
    }

    @Test
    void migratesTheLegacyFlatConfiguration(@TempDir Path tempDir) throws Exception {
        String previous = System.getProperty(MpmDataFolder.PROPERTY_DATA_FOLDER);
        System.setProperty(MpmDataFolder.PROPERTY_DATA_FOLDER, tempDir.toString());
        try {
            Path file = MpmFolders.getRemoteAccessFile()
                    .toPath();
            Files.createDirectories(file.getParent());
            Files.writeString(file, """
                    mpmPort: 10200
                    apiPort: 10201
                    password: "legacy"
                    sessionName: "phonic-garden"
                    launchSonoBus: false
                    sonoBusHeadless: false
                    sonoBusUdpPort: 55333
                    sonoBusUsername: "MPM"
                    sonoBusServer: "aoo.sonobus.net:10998"
                    sonoBusExecutable: ""
                    sonoBusSetupFile: ""
                    allowedSynths:
                      - Mininova
                    """);
            RemoteAccessSettings settings = new RemoteAccessSettingsService()
                    .getSettings();
            assertEquals(10200, settings.getServer()
                    .getMpmPort());
            assertEquals(10201, settings.getServer()
                    .getApiPort());
            assertEquals("legacy", settings.getServer()
                    .getPassword());
            assertEquals("phonic-garden", settings.getServer()
                    .getSessionName());
            assertFalse(settings.getServer()
                    .isLaunchSonoBus());
            assertFalse(settings.getServer()
                    .isSonoBusHeadless());
            assertEquals(55333, settings.getServer()
                    .getSonoBusUdpPort());
            assertEquals("aoo.sonobus.net:10998", settings.getServer()
                    .getSonoBusServer());
            assertEquals("phonic-garden", settings.getClient()
                    .getSessionName());
            assertEquals("aoo.sonobus.net:10998", settings.getClient()
                    .getSonoBusServer());
        } finally {
            if (previous == null) {
                System.clearProperty(MpmDataFolder.PROPERTY_DATA_FOLDER);
            } else {
                System.setProperty(MpmDataFolder.PROPERTY_DATA_FOLDER, previous);
            }
        }
    }
}
