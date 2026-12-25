package com.hypercube.mpm.app;

import com.hypercube.mpm.config.ClientSettings;
import com.hypercube.mpm.config.MpmDataFolder;
import com.hypercube.mpm.config.ServerSettings;
import com.hypercube.mpm.config.SonoBusJitterProfile;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

import javax.xml.parsers.DocumentBuilderFactory;
import java.io.File;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SonoBusSetupBuilderTest {
    @Test
    void clientSetupForcesTheUdpPortAndDisablesSendAudio(@TempDir Path tempDir) throws Exception {
        withDataFolder(tempDir, () -> {
            ClientSettings settings = new ClientSettings();
            settings.setSonoBusHeadless(true);
            settings.setMpmPort(55442);
            File setup = new SonoBusSetupBuilder().buildSetupFile(settings);

            assertEquals(new File(new File(tempDir.toFile(), MpmDataFolder.NETWORKING_FOLDER), MpmDataFolder.SONOBUS_CLIENT_SETUP_FILE), setup);
            assertTrue(setup.isFile());

            Document document = DocumentBuilderFactory.newInstance()
                    .newDocumentBuilder()
                    .parse(setup);
            assertEquals("55444", extraState(document).getAttribute("UseUdpPort"));
            assertEquals("1.0", param(document, "mastsendmute"));
            assertEquals("0.0", param(document, "mastrecvmute"));
            // Default LIVE profile forces a manual 20 ms jitter buffer.
            assertEquals("0.0", param(document, "defnetauto"));
            assertEquals("0.020", param(document, "defnetbuf"));
            assertFalse(document.getElementsByTagName("RecentConnections")
                    .getLength() > 0);
            assertFalse(document.getElementsByTagName("PeerStateCacheMap")
                    .getLength() > 0);
        });
    }

    @Test
    void clientSetupAppliesTheRecordingJitterProfile(@TempDir Path tempDir) throws Exception {
        withDataFolder(tempDir, () -> {
            ClientSettings settings = new ClientSettings();
            settings.setSonoBusJitterProfile(SonoBusJitterProfile.RECORDING);
            File setup = new SonoBusSetupBuilder().buildSetupFile(settings);
            Document document = DocumentBuilderFactory.newInstance()
                    .newDocumentBuilder()
                    .parse(setup);
            assertEquals("0.0", param(document, "defnetauto"));
            assertEquals("0.150", param(document, "defnetbuf"));
        });
    }

    @Test
    void clientSetupAppliesAutoAndAutoPlusJitterProfiles(@TempDir Path tempDir) throws Exception {
        withDataFolder(tempDir, () -> {
            ClientSettings settings = new ClientSettings();
            settings.setSonoBusJitterProfile(SonoBusJitterProfile.AUTO);
            File setup = new SonoBusSetupBuilder().buildSetupFile(settings);
            Document document = DocumentBuilderFactory.newInstance()
                    .newDocumentBuilder()
                    .parse(setup);
            assertEquals("2.0", param(document, "defnetauto"));
            assertEquals("0.020", param(document, "defnetbuf"));

            settings.setSonoBusJitterProfile(SonoBusJitterProfile.AUTO_PLUS);
            setup = new SonoBusSetupBuilder().buildSetupFile(settings);
            document = DocumentBuilderFactory.newInstance()
                    .newDocumentBuilder()
                    .parse(setup);
            assertEquals("1.0", param(document, "defnetauto"));
            assertEquals("0.020", param(document, "defnetbuf"));
        });
    }

    @Test
    void serverSetupForcesTheUdpPortAndSendsAudio(@TempDir Path tempDir) throws Exception {
        withDataFolder(tempDir, () -> {
            // The non-headless SonoBus startup settings are aligned on the same UDP port before
            // launch, so the setup can force the MPM derived port without stopping AOO (10999).
            ServerSettings settings = new ServerSettings();
            settings.setSonoBusHeadless(false);
            settings.setMpmPort(55442);
            File setup = new SonoBusSetupBuilder().buildSetupFile(settings);

            assertEquals(new File(new File(tempDir.toFile(), MpmDataFolder.NETWORKING_FOLDER), MpmDataFolder.SONOBUS_SERVER_SETUP_FILE), setup);
            assertTrue(setup.isFile());
            Document document = DocumentBuilderFactory.newInstance()
                    .newDocumentBuilder()
                    .parse(setup);
            assertEquals("55444", extraState(document).getAttribute("UseUdpPort"));
            assertEquals("0.0", param(document, "mastsendmute"));
            assertEquals("0.0", param(document, "mastrecvmute"));
            assertFalse(document.getElementsByTagName("RecentConnections")
                    .getLength() > 0);
            assertFalse(document.getElementsByTagName("PeerStateCacheMap")
                    .getLength() > 0);
        });
    }

    @Test
    void keepsTheUserChangesSavedInTheGeneratedSetup(@TempDir Path tempDir) throws Exception {
        withDataFolder(tempDir, () -> {
            // Simulate a setup saved by the user over the generated file: custom audio device
            // and custom mixer parameter, with an old UDP port.
            Document base;
            try (var in = SonoBusSetupBuilder.class.getResourceAsStream("/sonobus/default-setup.sonobus")) {
                base = DocumentBuilderFactory.newInstance()
                        .newDocumentBuilder()
                        .parse(in);
            }
            var audioSetup = (Element) base.getElementsByTagName("DEVICESETUP")
                    .item(0);
            audioSetup.setAttribute("audioOutputDeviceName", "ASIO Custom Output");
            var extraState = (Element) base.getElementsByTagName("ExtraState")
                    .item(0);
            extraState.setAttribute("UseUdpPort", "11111");
            File generated = new File(new File(tempDir.toFile(), MpmDataFolder.NETWORKING_FOLDER), MpmDataFolder.SONOBUS_SERVER_SETUP_FILE);
            generated.getParentFile()
                    .mkdirs();
            var transformer = javax.xml.transform.TransformerFactory.newInstance()
                    .newTransformer();
            transformer.transform(new javax.xml.transform.dom.DOMSource(base), new javax.xml.transform.stream.StreamResult(generated));

            ServerSettings settings = new ServerSettings();
            settings.setSonoBusHeadless(true);
            settings.setMpmPort(55442);
            new SonoBusSetupBuilder().buildSetupFile(settings);

            Document document = DocumentBuilderFactory.newInstance()
                    .newDocumentBuilder()
                    .parse(generated);
            assertEquals("ASIO Custom Output", document.getElementsByTagName("DEVICESETUP")
                    .item(0)
                    .getAttributes()
                    .getNamedItem("audioOutputDeviceName")
                    .getNodeValue());
            assertEquals("55444", document.getElementsByTagName("ExtraState")
                    .item(0)
                    .getAttributes()
                    .getNamedItem("UseUdpPort")
                    .getNodeValue());
        });
    }

    @Test
    void serverAndClientUseDistinctSetupFiles(@TempDir Path tempDir) throws Exception {
        withDataFolder(tempDir, () -> {
            ServerSettings server = new ServerSettings();
            server.setSonoBusHeadless(false);
            ClientSettings client = new ClientSettings();
            client.setSonoBusHeadless(true);
            SonoBusSetupBuilder builder = new SonoBusSetupBuilder();

            File serverSetup = builder.buildSetupFile(server);
            File clientSetup = builder.buildSetupFile(client);

            assertTrue(serverSetup.isFile());
            assertTrue(clientSetup.isFile());
            assertFalse(serverSetup.getName()
                    .equals(clientSetup.getName()));
            assertEquals(MpmDataFolder.SONOBUS_SERVER_SETUP_FILE, serverSetup.getName());
            assertEquals(MpmDataFolder.SONOBUS_CLIENT_SETUP_FILE, clientSetup.getName());
            assertEquals(MpmDataFolder.NETWORKING_FOLDER, serverSetup.getParentFile()
                    .getName());
            assertEquals(MpmDataFolder.NETWORKING_FOLDER, clientSetup.getParentFile()
                    .getName());
        });
    }

    private static Element extraState(Document document) {
        var nodes = document.getElementsByTagName("ExtraState");
        assertTrue(nodes.getLength() > 0);
        return (Element) nodes.item(0);
    }

    private static String param(Document document, String id) {
        NodeList params = document.getElementsByTagName("PARAM");
        for (int i = 0; i < params.getLength(); i++) {
            Element param = (Element) params.item(i);
            if (id.equals(param.getAttribute("id"))) {
                return param.getAttribute("value");
            }
        }
        return null;
    }

    private static void withDataFolder(Path tempDir, ThrowingRunnable action) throws Exception {
        String previous = System.getProperty(MpmDataFolder.PROPERTY_DATA_FOLDER);
        System.setProperty(MpmDataFolder.PROPERTY_DATA_FOLDER, tempDir.toString());
        try {
            action.run();
        } finally {
            if (previous == null) {
                System.clearProperty(MpmDataFolder.PROPERTY_DATA_FOLDER);
            } else {
                System.setProperty(MpmDataFolder.PROPERTY_DATA_FOLDER, previous);
            }
        }
    }

    @FunctionalInterface
    private interface ThrowingRunnable {
        void run() throws Exception;
    }
}
