package com.hypercube.mpm.app;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.w3c.dom.Document;
import org.w3c.dom.Element;

import javax.xml.parsers.DocumentBuilderFactory;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SonoBusUserSettingsTest {
    private static final String SETTINGS = """
            <?xml version="1.0" encoding="UTF-8"?>
            <PROPERTIES>
              <VALUE name="filterStateXML">
                <SonoBusAoO>
                  <PARAM id="defPeerLevel" value="1.0"/>
                  <ExtraState UseUdpPort="0"/>
                  <PeerStateCacheMap>
                    <PeerState name="MPM" netbuf="100.0" netbufauto="0"/>
                  </PeerStateCacheMap>
                </SonoBusAoO>
              </VALUE>
            </PROPERTIES>
            """;

    @Test
    void alignsTheUdpPortThenRestoresTheOriginalSettings(@TempDir Path tempDir) throws Exception {
        Path settings = tempDir.resolve("SonoBus.settings");
        Path backup = tempDir.resolve("networking/sonobus-user-settings.backup");
        Files.writeString(settings, SETTINGS);
        SonoBusUserSettings userSettings = new SonoBusUserSettings(settings.toFile(), backup.toFile());

        userSettings.alignUdpPort(10194);

        assertEquals("10194", useUdpPort(settings));
        assertEquals(0, peerCacheEntries(settings));
        assertTrue(Files.isRegularFile(backup));
        assertEquals(SETTINGS, Files.readString(backup));

        userSettings.restore();

        assertEquals("0", useUdpPort(settings));
        assertEquals(1, peerCacheEntries(settings));
        assertFalse(Files.exists(backup));
    }

    @Test
    void createsTheSettingsFileFromTheBundledTemplateAndRemovesItOnRestore(@TempDir Path tempDir) throws Exception {
        Path settings = tempDir.resolve("SonoBus/SonoBus.settings");
        Path backup = tempDir.resolve("networking/sonobus-user-settings.backup");
        SonoBusUserSettings userSettings = new SonoBusUserSettings(settings.toFile(), backup.toFile());

        userSettings.alignUdpPort(10194);

        assertTrue(Files.isRegularFile(settings));
        assertEquals("10194", useUdpPort(settings));
        assertFalse(Files.exists(backup));

        userSettings.restore();

        assertFalse(Files.exists(settings));
    }

    private static int peerCacheEntries(Path file) throws Exception {
        Document document = DocumentBuilderFactory.newInstance()
                .newDocumentBuilder()
                .parse(file.toFile());
        var nodes = document.getElementsByTagName("PeerStateCacheMap")
                .item(0)
                .getChildNodes();
        int count = 0;
        for (int i = 0; i < nodes.getLength(); i++) {
            if (nodes.item(i)
                    .getNodeType() == org.w3c.dom.Node.ELEMENT_NODE) {
                count++;
            }
        }
        return count;
    }

    private static String useUdpPort(Path file) throws Exception {
        Document document = DocumentBuilderFactory.newInstance()
                .newDocumentBuilder()
                .parse(file.toFile());
        Element extraState = (Element) document.getElementsByTagName("ExtraState")
                .item(0);
        return extraState.getAttribute("UseUdpPort");
    }
}
