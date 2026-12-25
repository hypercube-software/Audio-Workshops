package com.hypercube.mpm.config;

import com.hypercube.mpm.javafx.error.ApplicationError;
import jakarta.annotation.PostConstruct;
import lombok.Getter;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.MapperFeature;
import tools.jackson.dataformat.yaml.YAMLMapper;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * Load and persist the remote access settings ({@code remote-access.yaml}).
 * <p>The configuration is split into {@code server} and {@code client} sections. Old flat
 * configuration files are migrated to the new structure when loaded.</p>
 */
@Slf4j
@Service
public class RemoteAccessSettingsService {
    @Value("${midi.server.port:10192}")
    private int defaultMpmPort;
    @Value("${midi.server.password:}")
    private String defaultPassword;

    private RemoteAccessSettings settings;
    private transient boolean clientIdGenerated;

    @PostConstruct
    void load() {
        clientIdGenerated = false;
        settings = readSettings();
        if (clientIdGenerated) {
            // Persist the generated client id so it stays stable across restarts.
            save();
        }
    }

    public synchronized RemoteAccessSettings getSettings() {
        if (settings == null) {
            settings = readSettings();
        }
        return settings;
    }

    /**
     * Replace the current settings by a copy of {@code updated} and persist them.
     */
    public synchronized void update(RemoteAccessSettings updated) {
        settings = updated.copy();
        save();
    }

    /**
     * Apply a change to the current settings and persist it.
     */
    public synchronized void mutate(Consumer<RemoteAccessSettings> mutation) {
        RemoteAccessSettings current = getSettings();
        mutation.accept(current);
        save();
    }

    private static final int MAX_HOST_HISTORY = 20;

    public synchronized void save() {
        if (settings == null) {
            return;
        }
        rememberCurrentHosts(settings);
        File file = MpmFolders.getRemoteAccessFile();
        if (file.getParentFile() != null) {
            try {
                Files.createDirectories(file.getParentFile()
                        .toPath());
            } catch (IOException e) {
                throw new ApplicationError(e);
            }
        }
        var mapper = MpmYaml.builder()
                .disable(MapperFeature.DETECT_PARAMETER_NAMES)
                .build();
        mapper.writeValue(file, settings);
        log.debug("Remote access settings saved to {}", file.getAbsolutePath());
    }

    private RemoteAccessSettings readSettings() {
        File file = MpmFolders.getRemoteAccessFile();
        if (file.exists() && file.length() > 0) {
            var mapper = YAMLMapper.builder()
                    .disable(MapperFeature.DETECT_PARAMETER_NAMES)
                    .build();
            try {
                JsonNode root = mapper.readTree(file);
                RemoteAccessSettings loaded;
                if (root.has("server") || root.has("client")) {
                    loaded = mapper.treeToValue(root, RemoteAccessSettings.class);
                    applyLegacySonoBusServerModes(root, loaded);
                } else {
                    loaded = migrateLegacy(mapper.treeToValue(root, LegacySettings.class));
                }
                log.info("Remote access settings loaded from {}", file.getAbsolutePath());
                return sanitize(loaded);
            } catch (RuntimeException e) {
                log.warn("Unable to read {}, using defaults", file.getAbsolutePath(), e);
            }
        }
        return defaultSettings();
    }

    private RemoteAccessSettings defaultSettings() {
        RemoteAccessSettings defaults = new RemoteAccessSettings();
        if (defaultMpmPort > 0) {
            defaults.getServer()
                    .setMpmPort(defaultMpmPort);
        }
        String password = defaultPassword == null ? "" : defaultPassword;
        defaults.getServer()
                .setPassword(password);
        defaults.getClient()
                .setPassword(password);
        defaults.getClient()
                .setClientId(UUID.randomUUID()
                        .toString());
        defaults.setHostHistory(new ArrayList<>());
        return defaults;
    }

    private RemoteAccessSettings sanitize(RemoteAccessSettings loaded) {
        RemoteAccessSettings defaults = defaultSettings();
        if (loaded == null) {
            return defaults;
        }
        if (loaded.getServer() == null) {
            loaded.setServer(defaults.getServer());
        }
        if (loaded.getClient() == null) {
            loaded.setClient(defaults.getClient());
        }
        sanitizeSonoBus(loaded.getServer(), defaults.getServer());
        sanitizeSonoBus(loaded.getClient(), defaults.getClient());
        if (loaded.getClient()
                .getMpmHost() == null) {
            loaded.getClient()
                    .setMpmHost("");
        }
        if (loaded.getClient()
                .getMpmPort() <= 0) {
            loaded.getClient()
                    .setMpmPort(defaults.getClient()
                            .getMpmPort());
        }
        if (loaded.getClient()
                .getTransport() == null) {
            loaded.getClient()
                    .setTransport(defaults.getClient()
                            .getTransport());
        }
        if (loaded.getClient()
                .getWebSocketHost() == null) {
            loaded.getClient()
                    .setWebSocketHost("");
        }
        if (loaded.getClient()
                .getWebSocketPort() <= 0 || loaded.getClient()
                        .getWebSocketPort() > 65535) {
            loaded.getClient()
                    .setWebSocketPort(defaults.getClient()
                            .getWebSocketPort());
        }
        if (loaded.getClient()
                .getWebSocketPath() == null || loaded.getClient()
                        .getWebSocketPath()
                        .isBlank()) {
            loaded.getClient()
                    .setWebSocketPath(defaults.getClient()
                            .getWebSocketPath());
        }
        if (loaded.getServer()
                .getMpmHost() == null) {
            loaded.getServer()
                    .setMpmHost("");
        }
        if (loaded.getServer()
                .getMpmPort() <= 0) {
            loaded.getServer()
                    .setMpmPort(defaults.getServer()
                            .getMpmPort());
        }
        if (loaded.getServer()
                .getSonoBusPublicHost() == null) {
            loaded.getServer()
                    .setSonoBusPublicHost("");
        }
        if (loaded.getServer()
                .getTransport() == null) {
            loaded.getServer()
                    .setTransport(defaults.getServer()
                            .getTransport());
        }
        sanitizeTunnel(loaded.getClient(), defaults.getClient());
        sanitizeHostHistory(loaded);
        return loaded;
    }

    private void sanitizeHostHistory(RemoteAccessSettings loaded) {
        List<String> history = new ArrayList<>();
        addHosts(history, loaded.getHostHistory());
        addHosts(history, currentHosts(loaded));
        loaded.setHostHistory(history);
    }

    private void rememberCurrentHosts(RemoteAccessSettings current) {
        List<String> history = new ArrayList<>();
        if (current.getHostHistory() != null) {
            history.addAll(current.getHostHistory());
        }
        // Move the hosts of the saved settings to the front, newest first.
        for (String host : currentHosts(current)) {
            removeIgnoreCase(history, host);
            history.add(0, host);
        }
        current.setHostHistory(trimHistory(history));
    }

    private static List<String> currentHosts(RemoteAccessSettings settings) {
        List<String> hosts = new ArrayList<>();
        if (settings.getServer() != null) {
            hosts.add(settings.getServer()
                    .getMpmHost());
            hosts.add(settings.getServer()
                    .getSonoBusPublicHost());
        }
        if (settings.getClient() != null) {
            hosts.add(settings.getClient()
                    .getMpmHost());
            hosts.add(settings.getClient()
                    .getWebSocketHost());
        }
        return hosts;
    }

    private static void addHosts(List<String> target, List<String> hosts) {
        if (hosts == null) {
            return;
        }
        for (String host : hosts) {
            if (host == null) {
                continue;
            }
            String trimmed = host.trim();
            if (trimmed.isEmpty() || containsIgnoreCase(target, trimmed)) {
                continue;
            }
            target.add(trimmed);
        }
        while (target.size() > MAX_HOST_HISTORY) {
            target.remove(target.size() - 1);
        }
    }

    private static List<String> trimHistory(List<String> history) {
        List<String> result = new ArrayList<>();
        addHosts(result, history);
        return result;
    }

    private static boolean containsIgnoreCase(List<String> hosts, String host) {
        return hosts.stream()
                .anyMatch(existing -> existing.equalsIgnoreCase(host));
    }

    private static void removeIgnoreCase(List<String> hosts, String host) {
        hosts.removeIf(existing -> existing.equalsIgnoreCase(host));
    }

    private void sanitizeTunnel(ClientSettings client, ClientSettings defaults) {
        if (client.getClientId() == null || client.getClientId()
                .isBlank()) {
            client.setClientId(UUID.randomUUID()
                    .toString());
            clientIdGenerated = true;
        }
        if (client.getSonoBusTunnelLocalPort() < 1 || client.getSonoBusTunnelLocalPort() > 65535) {
            client.setSonoBusTunnelLocalPort(defaults.getSonoBusTunnelLocalPort());
        }
        if (client.getSonoBusTunnelPeerPort() < 1 || client.getSonoBusTunnelPeerPort() > 65535) {
            client.setSonoBusTunnelPeerPort(defaults.getSonoBusTunnelPeerPort());
        }
        if (client.getSonoBusTunnelMaxPeerPorts() < 1 || client.getSonoBusTunnelMaxPeerPorts() > 1024) {
            client.setSonoBusTunnelMaxPeerPorts(defaults.getSonoBusTunnelMaxPeerPorts());
        }
        if (client.getSonoBusTunnelAdvertiseHost() == null || client.getSonoBusTunnelAdvertiseHost()
                .isBlank()) {
            client.setSonoBusTunnelAdvertiseHost(defaults.getSonoBusTunnelAdvertiseHost());
        }
    }

    private void sanitizeSonoBus(SonoBusLaunchSettings loaded, SonoBusLaunchSettings defaults) {
        if (loaded.getPassword() == null) {
            loaded.setPassword(defaults.getPassword());
        }
        if (loaded.getSessionName() == null) {
            loaded.setSessionName(defaults.getSessionName());
        }
        if (loaded.getSonoBusServerMode() == null) {
            loaded.setSonoBusServerMode(defaults.getSonoBusServerMode());
        }
        if (loaded.getSonoBusUsername() == null || loaded.getSonoBusUsername()
                .isBlank()) {
            loaded.setSonoBusUsername(defaults.getSonoBusUsername());
        }
        if (loaded.getSonoBusExecutable() == null) {
            loaded.setSonoBusExecutable("");
        }
        if (loaded.getSonoBusSetupFile() == null) {
            loaded.setSonoBusSetupFile("");
        }
        if (loaded instanceof ClientSettings clientSettings && clientSettings.getSonoBusMode() == null) {
            clientSettings.setSonoBusMode(SonoBusClientMode.STANDALONE);
        }
        if (loaded instanceof ClientSettings clientSettings && clientSettings.getSonoBusJitterProfile() == null) {
            clientSettings.setSonoBusJitterProfile(SonoBusJitterProfile.LIVE);
        }
    }

    /**
     * Earlier structured files stored the SonoBus connection server as a free {@code host:port}.
     * Map it to the new public/private mode when the mode itself is absent.
     */
    private void applyLegacySonoBusServerModes(JsonNode root, RemoteAccessSettings loaded) {
        applyLegacySonoBusServerMode(root.get("server"), loaded.getServer());
        applyLegacySonoBusServerMode(root.get("client"), loaded.getClient());
    }

    private void applyLegacySonoBusServerMode(JsonNode section, SonoBusLaunchSettings target) {
        if (section == null || !section.isObject() || target == null) {
            return;
        }
        if (section.has("sonoBusServerMode")) {
            return;
        }
        JsonNode legacyServer = section.get("sonoBusServer");
        if (legacyServer == null || !legacyServer.isString() || legacyServer.asString()
                .isBlank()) {
            return;
        }
        target.setSonoBusServerMode(modeFromServer(legacyServer.asString()));
    }

    private SonoBusServerMode modeFromServer(String server) {
        if (server == null) {
            return SonoBusServerMode.PUBLIC;
        }
        return server.contains("aoo.sonobus.net")
                ? SonoBusServerMode.PUBLIC
                : SonoBusServerMode.PRIVATE;
    }

    private RemoteAccessSettings migrateLegacy(LegacySettings legacy) {
        RemoteAccessSettings settings = defaultSettings();
        if (legacy == null) {
            return settings;
        }
        ServerSettings server = settings.getServer();
        ClientSettings client = settings.getClient();
        if (legacy.getMpmPort() > 0) {
            server.setMpmPort(legacy.getMpmPort());
        }
        if (legacy.getPassword() != null) {
            server.setPassword(legacy.getPassword());
            client.setPassword(legacy.getPassword());
        }
        if (legacy.getSessionName() != null) {
            server.setSessionName(legacy.getSessionName());
            client.setSessionName(legacy.getSessionName());
        }
        if (legacy.getSonoBusServer() != null && !legacy.getSonoBusServer()
                .isBlank()) {
            SonoBusServerMode mode = modeFromServer(legacy.getSonoBusServer());
            server.setSonoBusServerMode(mode);
            client.setSonoBusServerMode(mode);
        }
        if (legacy.getSonoBusHeadless() != null) {
            server.setSonoBusHeadless(legacy.getSonoBusHeadless());
            client.setSonoBusHeadless(legacy.getSonoBusHeadless());
        }
        if (legacy.getSonoBusUsername() != null && !legacy.getSonoBusUsername()
                .isBlank()) {
            server.setSonoBusUsername(legacy.getSonoBusUsername());
            client.setSonoBusUsername(legacy.getSonoBusUsername());
        }
        if (legacy.getSonoBusExecutable() != null) {
            server.setSonoBusExecutable(legacy.getSonoBusExecutable());
            client.setSonoBusExecutable(legacy.getSonoBusExecutable());
        }
        if (legacy.getSonoBusSetupFile() != null) {
            server.setSonoBusSetupFile(legacy.getSonoBusSetupFile());
            client.setSonoBusSetupFile(legacy.getSonoBusSetupFile());
        }
        if (legacy.getLaunchSonoBus() != null) {
            server.setLaunchSonoBus(legacy.getLaunchSonoBus());
        }
        return settings;
    }

    /**
     * Shape of the flat {@code remote-access.yaml} written by earlier versions.
     */
    @Getter
    @Setter
    @com.fasterxml.jackson.annotation.JsonIgnoreProperties(ignoreUnknown = true)
    private static class LegacySettings {
        private int mpmPort = 10192;
        private String password = "";
        private String sessionName = "";
        private Boolean launchSonoBus = true;
        private Boolean sonoBusHeadless = true;
        private String sonoBusUsername = "MPM";
        private String sonoBusServer = "";
        private String sonoBusExecutable = "";
        private String sonoBusSetupFile = "";
    }
}
