package com.hypercube.mpm.app;

import com.hypercube.mpm.config.MpmFolders;
import com.hypercube.mpm.config.SonoBusLaunchSettings;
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
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * Build the SonoBus setup file passed to {@code SonoBus --load-setup}.
 * <p>Server and client modes use distinct generated files
 * ({@code sonobus-mpm-server.sonobus} and {@code sonobus-mpm-client.sonobus}) because their
 * audio roles differ: the server sends audio, the client is receive-only. Each setup is derived
 * from the user's SonoBus settings (or from the bundled template), preserves the audio device
 * selection already configured in SonoBus and applies the UDP port and audio role settings.</p>
 */
@Slf4j
@Component
public class SonoBusSetupBuilder {
    private static final String BUNDLED_TEMPLATE = "/sonobus/default-setup.sonobus";

    /**
     * Create the setup file in the MPM data folder.
     *
     * @return the generated file, ready to be passed to {@code --load-setup}
     */
    public File buildSetupFile(SonoBusLaunchSettings settings) {
        boolean clientMode = settings.isClientMode();
        File setupFile = clientMode ? MpmFolders.getSonoBusClientSetupFile() : MpmFolders.getSonoBusServerSetupFile();
        Document base;
        try {
            base = loadBaseDocument(settings, setupFile);
        } catch (Exception e) {
            throw new IllegalStateException("Unable to read a SonoBus setup file", e);
        }
        try {
            Document output = newDocument();
            Element properties = output.createElement("PROPERTIES");
            output.appendChild(properties);

            Element filterState = findValueChild(base, "filterStateXML");
            if (filterState == null) {
                throw new IllegalStateException("The SonoBus setup file has no filterStateXML value");
            }
            Element sonoBus = importElement(output, filterState);
            if (settings.isSonoBusHeadless()) {
                configureUdpPort(output, sonoBus, settings.getSonoBusUdpPort());
            } else {
                // In the standalone GUI application, loading a setup whose UseUdpPort differs
                // from the active one triggers SonoBusAudioProcessor.setUseSpecificUdpPort(),
                // which calls cleanupAoo() and stops the embedded AOO connection server on port
                // 10999 without restarting it. The GUI then cannot connect to its own server.
                // Setting UseUdpPort to 0 makes setUseSpecificUdpPort() a no-op, so SonoBus
                // keeps its currently bound UDP port and the embedded server stays alive.
                configureUdpPort(output, sonoBus, 0);
            }
            removeRecentData(sonoBus);
            applyRoleAudioSettings(output, sonoBus, clientMode);
            Element filterValue = output.createElement("VALUE");
            filterValue.setAttribute("name", "filterStateXML");
            filterValue.appendChild(sonoBus);
            properties.appendChild(filterValue);

            Element audioState = findValueChild(base, "audioSetup");
            Element audioValue = output.createElement("VALUE");
            audioValue.setAttribute("name", "audioSetup");
            if (audioState != null) {
                audioValue.appendChild(importElement(output, audioState));
            } else {
                audioValue.appendChild(defaultAudioSetup(output));
            }
            properties.appendChild(audioValue);

            if (setupFile.getParentFile() != null) {
                Files.createDirectories(setupFile.getParentFile()
                        .toPath());
            }
            var transformerFactory = TransformerFactory.newInstance();
            var transformer = transformerFactory.newTransformer();
            transformer.setOutputProperty(OutputKeys.INDENT, "yes");
            transformer.setOutputProperty(OutputKeys.ENCODING, "UTF-8");
            transformer.transform(new DOMSource(output), new StreamResult(setupFile));
            if (settings.isSonoBusHeadless()) {
                log.info("SonoBus {} setup written to {} (UDP port {})", clientMode ? "client" : "server",
                        setupFile.getAbsolutePath(), settings.getSonoBusUdpPort());
            } else {
                log.info("SonoBus {} setup written to {} (UDP port left to the current SonoBus setting to keep the embedded connection server)",
                        clientMode ? "client" : "server", setupFile.getAbsolutePath());
            }
            return setupFile;
        } catch (Exception e) {
            throw new IllegalStateException("Unable to generate the SonoBus setup file", e);
        }
    }

    private Document loadBaseDocument(SonoBusLaunchSettings settings, File modeSetupFile) throws Exception {
        File explicitSetup = blankToNull(settings.getSonoBusSetupFile())
                .map(File::new)
                .filter(File::isFile)
                .orElse(null);
        if (explicitSetup != null) {
            log.info("Using configured SonoBus setup file {}", explicitSetup.getAbsolutePath());
            try (InputStream in = new FileInputStream(explicitSetup)) {
                return parse(in);
            }
        }
        File generatedSetup = modeSetupFile;
        if (generatedSetup.isFile()) {
            try {
                log.info("Reusing existing generated SonoBus setup {}", generatedSetup.getAbsolutePath());
                try (InputStream in = new FileInputStream(generatedSetup)) {
                    return parse(in);
                }
            } catch (Exception e) {
                log.warn("Unable to read {}, regenerating it from the SonoBus settings", generatedSetup.getAbsolutePath(), e);
            }
        }
        Optional<File> userSettings = findUserSonoBusSettings();
        if (userSettings.isPresent()) {
            log.info("Using the SonoBus settings {} as setup template", userSettings.get()
                    .getAbsolutePath());
            try (InputStream in = new FileInputStream(userSettings.get())) {
                return parse(in);
            } catch (Exception e) {
                log.warn("Unable to read {}, falling back to the bundled SonoBus setup", userSettings.get()
                        .getAbsolutePath(), e);
            }
        }
        try (InputStream in = SonoBusSetupBuilder.class.getResourceAsStream(BUNDLED_TEMPLATE)) {
            if (in == null) {
                throw new IllegalStateException("Missing bundled resource " + BUNDLED_TEMPLATE);
            }
            return parse(in);
        }
    }

    private Document parse(InputStream in) throws Exception {
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
        factory.setExpandEntityReferences(false);
        return factory.newDocumentBuilder()
                .parse(in);
    }

    private Document newDocument() throws Exception {
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
        return factory.newDocumentBuilder()
                .newDocument();
    }

    private Element findValueChild(Document document, String name) {
        NodeList values = document.getElementsByTagName("VALUE");
        for (int i = 0; i < values.getLength(); i++) {
            Node node = values.item(i);
            if (node instanceof Element element && name.equals(element.getAttribute("name"))) {
                for (Node child = element.getFirstChild(); child != null; child = child.getNextSibling()) {
                    if (child instanceof Element childElement) {
                        return childElement;
                    }
                }
            }
        }
        return null;
    }

    private Element importElement(Document output, Element element) {
        return (Element) output.importNode(element, true);
    }

    private void configureUdpPort(Document document, Element sonoBusState, int udpPort) {
        Element extraState = findOrCreateExtraState(document, sonoBusState);
        extraState.setAttribute("UseUdpPort", Integer.toString(udpPort));
    }

    private Element findOrCreateExtraState(Document document, Element sonoBusState) {
        NodeList extras = sonoBusState.getElementsByTagName("ExtraState");
        if (extras.getLength() > 0 && extras.item(0) instanceof Element existing) {
            return existing;
        }
        Element extraState = document.createElement("ExtraState");
        sonoBusState.appendChild(extraState);
        return extraState;
    }

    /**
     * A client only receives the audio of the remote synthesizers: disable all outgoing audio.
     * The server keeps sending its local audio to the client.
     */
    private void applyRoleAudioSettings(Document document, Element sonoBusState, boolean clientMode) {
        if (clientMode) {
            setParam(document, sonoBusState, "mastsendmute", "1.0");
            setParam(document, sonoBusState, "mastrecvmute", "0.0");
            setParam(document, sonoBusState, "sendfileaudio", "0.0");
            setParam(document, sonoBusState, "sendmetaudio", "0.0");
            setParam(document, sonoBusState, "sendsoundboardaudio", "0.0");
        } else {
            setParam(document, sonoBusState, "mastsendmute", "0.0");
            setParam(document, sonoBusState, "mastrecvmute", "0.0");
        }
    }

    private void setParam(Document document, Element sonoBusState, String id, String value) {
        NodeList params = sonoBusState.getElementsByTagName("PARAM");
        for (int i = 0; i < params.getLength(); i++) {
            if (params.item(i) instanceof Element param && id.equals(param.getAttribute("id"))) {
                param.setAttribute("value", value);
                return;
            }
        }
        Element param = document.createElement("PARAM");
        param.setAttribute("id", id);
        param.setAttribute("value", value);
        sonoBusState.appendChild(param);
    }

    private void removeRecentData(Element sonoBusState) {
        List<Element> toRemove = new ArrayList<>();
        addElements(sonoBusState, "RecentConnections", toRemove);
        addElements(sonoBusState, "PeerStateCacheMap", toRemove);
        for (Element element : toRemove) {
            if (element.getParentNode() != null) {
                element.getParentNode()
                        .removeChild(element);
            }
        }
    }

    private void addElements(Element root, String tagName, List<Element> target) {
        NodeList nodes = root.getElementsByTagName(tagName);
        for (int i = 0; i < nodes.getLength(); i++) {
            if (nodes.item(i) instanceof Element element) {
                target.add(element);
            }
        }
    }

    /**
     * Minimal audio device setup used only when the user has no SonoBus settings yet. Once the
     * user configures the ASIO driver and the stereo ports in SonoBus, those settings are reused
     * automatically (or the configured {@code sonoBusSetupFile} can be used instead).
     */
    private Element defaultAudioSetup(Document document) {
        Element setup = document.createElement("DEVICESETUP");
        String os = System.getProperty("os.name", "")
                .toLowerCase(Locale.ROOT);
        String deviceType;
        if (os.contains("win")) {
            deviceType = "Windows Audio";
        } else if (os.contains("mac")) {
            deviceType = "CoreAudio";
        } else {
            deviceType = "ALSA";
        }
        setup.setAttribute("deviceType", deviceType);
        setup.setAttribute("audioOutputDeviceName", "");
        setup.setAttribute("audioInputDeviceName", "");
        setup.setAttribute("audioDeviceRate", "48000.0");
        setup.setAttribute("audioDeviceBufferSize", "256");
        return setup;
    }

    private Optional<File> findUserSonoBusSettings() {
        List<File> candidates = new ArrayList<>();
        String home = System.getProperty("user.home", ".");
        String os = System.getProperty("os.name", "")
                .toLowerCase(Locale.ROOT);
        if (os.contains("win")) {
            String appData = Optional.ofNullable(System.getenv("APPDATA"))
                    .orElse(home + "\\AppData\\Roaming");
            candidates.add(new File(appData, "SonoBus/SonoBus.settings"));
        } else if (os.contains("mac")) {
            candidates.add(new File(home, "Library/Application Support/SonoBus/SonoBus.settings"));
        } else {
            candidates.add(new File(home, ".config/sonobus/SonoBus.settings"));
        }
        return candidates.stream()
                .filter(File::isFile)
                .findFirst();
    }

    private Optional<String> blankToNull(String value) {
        if (value == null || value.isBlank()) {
            return Optional.empty();
        }
        return Optional.of(value.trim());
    }
}
