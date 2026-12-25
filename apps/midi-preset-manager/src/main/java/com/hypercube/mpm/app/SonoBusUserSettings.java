package com.hypercube.mpm.app;

import com.hypercube.mpm.config.MpmFolders;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.transform.OutputKeys;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.util.Locale;
import java.util.Optional;

/**
 * Align the SonoBus startup settings file with the MPM derived UDP port before launching the
 * SonoBus GUI.
 * <p>SonoBus loads its own settings before creating its window and its embedded connection
 * server (port 10999). Loading the MPM setup file afterwards with a different {@code UseUdpPort}
 * stops that embedded server. Writing the port into the startup settings first makes the setup
 * load a no-op for the UDP port, so the embedded server stays alive.</p>
 * <p>The original settings file is backed up in the MPM networking folder and restored when
 * SonoBus stops.</p>
 */
@Slf4j
@Component
public class SonoBusUserSettings {
    private static final String BUNDLED_TEMPLATE = "/sonobus/default-setup.sonobus";

    private final File settingsFile;
    /**
     * Null in the Spring bean so the backup location follows the current MPM data folder.
     */
    private final File fixedBackupFile;
    private boolean createdFile;
    private boolean patched;

    public SonoBusUserSettings() {
        this(defaultSettingsFile(), null);
    }

    /**
     * Constructor used by tests to redirect both files to a temporary folder.
     */
    SonoBusUserSettings(File settingsFile, File backupFile) {
        this.settingsFile = settingsFile;
        this.fixedBackupFile = backupFile;
    }

    /**
     * @return the SonoBus settings file in the user application data folder
     */
    public static File defaultSettingsFile() {
        String home = System.getProperty("user.home", ".");
        String os = System.getProperty("os.name", "")
                .toLowerCase(Locale.ROOT);
        if (os.contains("win")) {
            String appData = Optional.ofNullable(System.getenv("APPDATA"))
                    .orElse(home + "\\AppData\\Roaming");
            return new File(appData, "SonoBus/SonoBus.settings");
        }
        if (os.contains("mac")) {
            return new File(home, "Library/Application Support/SonoBus/SonoBus.settings");
        }
        return new File(home, ".config/sonobus/SonoBus.settings");
    }

    public File getSettingsFile() {
        return settingsFile;
    }

    private File backupFile() {
        return fixedBackupFile != null ? fixedBackupFile : MpmFolders.getSonoBusUserSettingsBackupFile();
    }

    /**
     * Back up the user settings if needed and write {@code UseUdpPort = udpPort} into them.
     */
    public synchronized void alignUdpPort(int udpPort) {
        File backup = backupFile();
        try {
            if (backup.isFile()) {
                // A previous run stopped before restoring the user settings.
                copy(backup, settingsFile);
            } else if (settingsFile.isFile()) {
                copy(settingsFile, backup);
            } else {
                createdFile = true;
            }
            Document document;
            if (settingsFile.isFile()) {
                try (InputStream in = new FileInputStream(settingsFile)) {
                    document = parse(in);
                }
            } else {
                try (InputStream in = SonoBusUserSettings.class.getResourceAsStream(BUNDLED_TEMPLATE)) {
                    if (in == null) {
                        throw new IllegalStateException("Missing bundled resource " + BUNDLED_TEMPLATE);
                    }
                    document = parse(in);
                }
            }
            Element extraState = findOrCreateExtraState(document);
            extraState.setAttribute("UseUdpPort", Integer.toString(udpPort));
            // SonoBus caches per-peer settings (including jitter buffer mode/size) in
            // PeerStateCacheMap and reuses them when a peer with the same name joins. The
            // setup file is loaded with includecache=false, so the only way to let the setup's
            // defnetbuf/defnetauto defaults apply is to clear the cache in the temporary user
            // settings file (restored when SonoBus stops).
            clearPeerCache(document);
            write(document, settingsFile);
            patched = true;
            log.info("SonoBus settings {} aligned on UDP port {}", settingsFile.getAbsolutePath(), udpPort);
        } catch (Exception e) {
            restore();
            throw new IllegalStateException("Unable to prepare the SonoBus settings for UDP port " + udpPort, e);
        }
    }

    /**
     * Restore the original SonoBus settings file, or remove the file created by MPM.
     */
    public synchronized void restore() {
        if (!patched && !createdFile) {
            return;
        }
        File backup = backupFile();
        try {
            if (backup.isFile()) {
                copy(backup, settingsFile);
                if (!backup.delete()) {
                    log.warn("Unable to delete the SonoBus settings backup {}", backup.getAbsolutePath());
                }
            } else if (createdFile && settingsFile.exists() && !settingsFile.delete()) {
                log.warn("Unable to delete the SonoBus settings file {}", settingsFile.getAbsolutePath());
            }
        } catch (IOException e) {
            log.warn("Unable to restore the SonoBus settings {}", settingsFile.getAbsolutePath(), e);
        } finally {
            patched = false;
            createdFile = false;
        }
    }

    private void copy(File source, File target) throws IOException {
        if (target.getParentFile() != null) {
            Files.createDirectories(target.getParentFile()
                    .toPath());
        }
        Files.copy(source.toPath(), target.toPath(), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
    }

    private Document parse(InputStream in) throws Exception {
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
        factory.setExpandEntityReferences(false);
        return factory.newDocumentBuilder()
                .parse(in);
    }

    private void write(Document document, File target) throws Exception {
        if (target.getParentFile() != null) {
            Files.createDirectories(target.getParentFile()
                    .toPath());
        }
        var transformerFactory = TransformerFactory.newInstance();
        var transformer = transformerFactory.newTransformer();
        transformer.setOutputProperty(OutputKeys.INDENT, "yes");
        transformer.setOutputProperty(OutputKeys.ENCODING, "UTF-8");
        transformer.transform(new DOMSource(document), new StreamResult(target));
    }

    private void clearPeerCache(Document document) {
        Element sonoBus = findSonoBusRoot(document);
        NodeList caches = sonoBus.getElementsByTagName("PeerStateCacheMap");
        Element cache;
        if (caches.getLength() > 0 && caches.item(0) instanceof Element existing) {
            cache = existing;
            while (cache.hasChildNodes()) {
                cache.removeChild(cache.getFirstChild());
            }
        } else {
            cache = document.createElement("PeerStateCacheMap");
            sonoBus.appendChild(cache);
        }
    }

    private Element findOrCreateExtraState(Document document) {
        NodeList extras = document.getElementsByTagName("ExtraState");
        if (extras.getLength() > 0 && extras.item(0) instanceof Element existing) {
            return existing;
        }
        Element sonoBus = findSonoBusRoot(document);
        Element extraState = document.createElement("ExtraState");
        sonoBus.appendChild(extraState);
        return extraState;
    }

    private Element findSonoBusRoot(Document document) {
        NodeList values = document.getElementsByTagName("VALUE");
        for (int i = 0; i < values.getLength(); i++) {
            Node node = values.item(i);
            if (node instanceof Element element && "filterStateXML".equals(element.getAttribute("name"))) {
                for (Node child = element.getFirstChild(); child != null; child = child.getNextSibling()) {
                    if (child instanceof Element childElement) {
                        return childElement;
                    }
                }
            }
        }
        throw new IllegalStateException("The SonoBus settings file has no filterStateXML value");
    }
}
