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
            assertEquals(10194, settings.getServer()
                    .getSonoBusUdpPort());
            assertEquals(10193, settings.getServer()
                    .getApiPort());
            assertEquals(SonoBusServerMode.PUBLIC, settings.getServer()
                    .getSonoBusServerMode());
            assertEquals("aoo.sonobus.net:10998", settings.getServer()
                    .getSonoBusServer());
            assertFalse(settings.getServer()
                    .isSonoBusHeadless());
            assertEquals(SonoBusServerMode.PUBLIC, settings.getClient()
                    .getSonoBusServerMode());
            assertEquals("aoo.sonobus.net:10998", settings.getClient()
                    .getSonoBusServer());
            assertEquals(10192, settings.getClient()
                    .getMpmPort());
            assertEquals("aoo.sonobus.net:10998", settings.getClient()
                    .resolveSonoBusServer());
            assertEquals(SonoBusClientMode.STANDALONE, settings.getClient()
                    .getSonoBusMode());

            RemoteAccessSettings updated = settings.copy();
            updated.getServer()
                    .setPassword("secret");
            updated.getServer()
                    .setSessionName("phonic-garden");
            updated.getServer()
                    .setMpmHost("192.168.1.10");
            updated.getServer()
                    .setSonoBusServerMode(SonoBusServerMode.PRIVATE);
            updated.getClient()
                    .setMpmHost("192.168.1.10");
            updated.getClient()
                    .setMpmPort(10200);
            updated.getClient()
                    .setSonoBusServerMode(SonoBusServerMode.PRIVATE);
            updated.getClient()
                    .setSessionName("phonic-garden");
            updated.getClient()
                    .setPassword("secret");
            updated.getClient()
                    .setSonoBusMode(SonoBusClientMode.VST);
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
            assertTrue(yaml.contains("sonoBusServerMode: \"PRIVATE\""), yaml);
            assertTrue(yaml.contains("sonoBusMode: \"VST\""), yaml);
            assertFalse(yaml.contains("apiPort:"), yaml);
            assertFalse(yaml.contains("sonoBusUdpPort:"), yaml);

            RemoteAccessSettingsService second = new RemoteAccessSettingsService();
            RemoteAccessSettings reloaded = second.getSettings();
            assertEquals("secret", reloaded.getServer()
                    .getPassword());
            assertEquals("phonic-garden", reloaded.getServer()
                    .getSessionName());
            assertEquals(10194, reloaded.getServer()
                    .getSonoBusUdpPort());
            assertEquals("192.168.1.10", reloaded.getServer()
                    .getMpmHost());
            assertEquals("192.168.1.10:10999", reloaded.getServer()
                    .getSonoBusServer());
            assertTrue(reloaded.getServer()
                    .isLaunchSonoBus());
            assertEquals("192.168.1.10", reloaded.getClient()
                    .getMpmHost());
            assertEquals(1, reloaded.getHostHistory()
                    .stream()
                    .filter("192.168.1.10"::equals)
                    .count());
            assertTrue(reloaded.getHostHistory()
                    .contains("192.168.1.10"));
            assertEquals(10200, reloaded.getClient()
                    .getMpmPort());
            assertEquals(10202, reloaded.getClient()
                    .getSonoBusUdpPort());
            assertEquals("phonic-garden", reloaded.getClient()
                    .getSessionName());
            assertEquals("secret", reloaded.getClient()
                    .getPassword());
            assertEquals(SonoBusServerMode.PRIVATE, reloaded.getClient()
                    .getSonoBusServerMode());
            assertEquals(SonoBusClientMode.VST, reloaded.getClient()
                    .getSonoBusMode());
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
    void derivesThePrivateSonoBusServerFromTheMpmHost(@TempDir Path tempDir) throws Exception {
        String previous = System.getProperty(MpmDataFolder.PROPERTY_DATA_FOLDER);
        System.setProperty(MpmDataFolder.PROPERTY_DATA_FOLDER, tempDir.toString());
        try {
            ClientSettings client = new ClientSettings();
            client.setMpmHost("phonic.example.com");
            assertEquals("aoo.sonobus.net:10998", client.resolveSonoBusServer());

            client.setSonoBusServerMode(SonoBusServerMode.PRIVATE);
            assertEquals("phonic.example.com:10999", client.resolveSonoBusServer());

            client.setSonoBusServerMode(SonoBusServerMode.PUBLIC);
            assertEquals("aoo.sonobus.net:10998", client.resolveSonoBusServer());

            ServerSettings server = new ServerSettings();
            server.setSonoBusServerMode(SonoBusServerMode.PRIVATE);
            assertEquals("127.0.0.1:10999", server.getSonoBusServer());
            server.setMpmHost("phonic.example.com");
            assertEquals("phonic.example.com:10999", server.getSonoBusServer());
            server.setSonoBusServerMode(SonoBusServerMode.PUBLIC);
            assertEquals("aoo.sonobus.net:10998", server.getSonoBusServer());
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
            assertEquals(10202, settings.getServer()
                    .getSonoBusUdpPort());
            assertEquals(SonoBusServerMode.PUBLIC, settings.getServer()
                    .getSonoBusServerMode());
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

    @Test
    void infersTheModeFromALegacyStructuredServerValue(@TempDir Path tempDir) throws Exception {
        String previous = System.getProperty(MpmDataFolder.PROPERTY_DATA_FOLDER);
        System.setProperty(MpmDataFolder.PROPERTY_DATA_FOLDER, tempDir.toString());
        try {
            Path file = MpmFolders.getRemoteAccessFile()
                    .toPath();
            Files.createDirectories(file.getParent());
            Files.writeString(file, """
                    server:
                      mpmPort: 10192
                      apiPort: 10193
                      sonoBusUdpPort: 55207
                      sonoBusServer: "127.0.0.1:10999"
                    client:
                      mpmHost: "192.168.1.10"
                      mpmPort: 10192
                      sonoBusServer: "aoo.sonobus.net:10998"
                    """);
            RemoteAccessSettings settings = new RemoteAccessSettingsService()
                    .getSettings();
            assertEquals(SonoBusServerMode.PRIVATE, settings.getServer()
                    .getSonoBusServerMode());
            assertEquals("127.0.0.1:10999", settings.getServer()
                    .getSonoBusServer());
            assertEquals(SonoBusServerMode.PUBLIC, settings.getClient()
                    .getSonoBusServerMode());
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
