package com.hypercube.mpm.config;

import com.hypercube.workshop.midiworkshop.api.ports.remote.client.transport.RemoteTransportMode;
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
            assertEquals(ServerAccessMode.DIRECT, settings.getServer()
                    .getMode());
            assertEquals("127.0.0.1:10999", settings.getServer()
                    .getSonoBusServer());
            assertFalse(settings.getServer()
                    .isSonoBusHeadless());
            assertEquals(RemoteTransportMode.DIRECT, settings.getClient()
                    .getTransport());
            assertEquals("", settings.getClient()
                    .getSonoBusServer());
            assertEquals(10192, settings.getClient()
                    .getMpmPort());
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
                    .setMode(ServerAccessMode.WEB_DIRECT);
            updated.getClient()
                    .setMpmHost("192.168.1.10");
            updated.getClient()
                    .setMpmPort(10200);
            updated.getClient()
                    .setTransport(RemoteTransportMode.WEB);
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
            assertTrue(yaml.contains("WEB_DIRECT"), yaml);
            assertTrue(yaml.contains("sonoBusMode: \"VST\""), yaml);
            assertFalse(yaml.contains("sonoBusServerMode"), yaml);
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
            assertEquals(ServerAccessMode.WEB_DIRECT, reloaded.getServer()
                    .getMode());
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
            assertEquals(RemoteTransportMode.WEB, reloaded.getClient()
                    .getTransport());
            assertEquals(SonoBusClientMode.VST, reloaded.getClient()
                    .getSonoBusMode());
            assertEquals("", reloaded.getClient()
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
    void derivesTheSonoBusServerFromTheModeAndMpmHost(@TempDir Path tempDir) throws Exception {
        String previous = System.getProperty(MpmDataFolder.PROPERTY_DATA_FOLDER);
        System.setProperty(MpmDataFolder.PROPERTY_DATA_FOLDER, tempDir.toString());
        try {
            ClientSettings client = new ClientSettings();
            client.setMpmHost("phonic.example.com");
            assertEquals("", client.getSonoBusServer());

            client.setSonoBusConnectionMode(com.hypercube.workshop.midiworkshop.api.ports.remote.msg.SonoBusMode.DIRECT);
            client.setSonoBusServerOverride("203.0.113.42:10999");
            assertEquals("203.0.113.42:10999", client.resolveSonoBusServer());

            ServerSettings server = new ServerSettings();
            assertEquals("127.0.0.1:10999", server.getSonoBusServer());
            server.setMpmHost("phonic.example.com");
            assertEquals("phonic.example.com:10999", server.getSonoBusServer());
            server.setMode(ServerAccessMode.WEB);
            assertEquals("127.0.0.1:10999", server.getSonoBusServer());
            server.setMode(ServerAccessMode.WEB_DIRECT);
            assertEquals("phonic.example.com:10999", server.getSonoBusServer());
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
            assertEquals(ServerAccessMode.DIRECT, settings.getServer()
                    .getMode());
            assertEquals("phonic-garden", settings.getClient()
                    .getSessionName());
            assertEquals("", settings.getClient()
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
