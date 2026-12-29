package com.hypercube.mpm.app;

import com.hypercube.mpm.config.ConfigurationService;
import com.hypercube.mpm.config.RemoteAccessSettingsService;
import com.hypercube.mpm.config.ServerSettings;
import com.hypercube.mpm.model.MainModel;
import com.hypercube.workshop.midiworkshop.api.ports.remote.msg.SonoBusMode;
import com.hypercube.workshop.midiworkshop.api.ports.remote.server.NetworkServer;
import com.hypercube.workshop.midiworkshop.api.ports.remote.server.PlayoutDelayListener;
import com.hypercube.workshop.midiworkshop.api.ports.remote.server.WebSocketNetworkServer;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;

/**
 * Start and stop the MIDI network server from the JavaFX application.
 * <p>The server shares the MIDI ports and the device library of {@link ConfigurationService}, so it
 * can run alongside the main window. Its listening state is mirrored in
 * {@link MainModel#isServerListening()} for the menu and the status indicator.</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class NetworkServerService {
    private final NetworkServer networkServer;
    private final WebSocketNetworkServer webSocketNetworkServer;
    private final ConfigurationService configurationService;
    private final RemoteAccessSettingsService settingsService;
    private final MainModel model = MainModel.getObservableInstance();
    private final Object delayLock = new Object();
    private final Map<Long, Long> sessionDelays = new HashMap<>();
    private volatile int configuredPort = 10192;

    @PostConstruct
    void init() {
        configuredPort = settingsService.getSettings()
                .getServer()
                .getMpmPort();
        networkServer.addListeningListener(this::onListeningChanged);
        networkServer.addPlayoutDelayListener(new PlayoutDelayListener() {
            @Override
            public void onPlayoutDelayMeasured(long networkId, long delayMs) {
                synchronized (delayLock) {
                    sessionDelays.put(networkId, delayMs);
                    updatePlayoutDelayInfo();
                }
            }

            @Override
            public void onSessionClosed(long networkId) {
                synchronized (delayLock) {
                    sessionDelays.remove(networkId);
                    updatePlayoutDelayInfo();
                }
            }
        });
    }

    private void onListeningChanged(boolean listening) {
        model.setServerListening(listening);
        synchronized (delayLock) {
            if (!listening) {
                sessionDelays.clear();
            }
            updatePlayoutDelayInfo();
        }
    }

    /**
     * Show the fixed playout delay when one is configured, otherwise the highest delay measured
     * among the active network sessions. Nothing is displayed while the server is stopped or
     * before the first automatic probe completes.
     */
    private void updatePlayoutDelayInfo() {
        long delayMs = -1L;
        if (networkServer.isListening()) {
            if (!networkServer.isAutoPlayoutDelay()) {
                delayMs = networkServer.getPlayoutDelayMs();
            } else {
                delayMs = sessionDelays.values()
                        .stream()
                        .mapToLong(Long::longValue)
                        .max()
                        .orElse(-1L);
            }
        }
        if (delayMs >= 0L) {
            model.setPlayoutDelayInfo(delayMs + " ms");
        } else {
            model.setPlayoutDelayInfo("");
        }
    }

    /**
     * Start listening on the configured port in manual ({@code ALL}) mode.
     *
     * @throws RuntimeException when the port cannot be bound
     */
    public synchronized void start() {
        var settings = settingsService.getSettings()
                .getServer();
        configureTiming(settings);
        start(settings.getMpmPort(), settings.getPassword(), settings.getSessionName(), null);
    }

    /**
     * Apply the timing settings of a managed session before the network server starts.
     */
    public void configureTiming(ServerSettings settings) {
        if (settings != null) {
            networkServer.setPlayoutDelayMs(settings.getMidiPlayoutDelayMs());
            networkServer.setMaxLatenessMs(settings.getMidiMaxLatenessMs());
            synchronized (delayLock) {
                updatePlayoutDelayInfo();
            }
        }
    }

    /**
     * Start listening with an explicit managed session configuration.
     *
     * @param port           TCP and UDP port to listen on
     * @param password       session password, empty to disable authentication
     * @param sessionName    name of the session presented to clients
     * @param allowedSynths  device allowlist for this session, {@code null} for all devices
     */
    public synchronized void start(int port, String password, String sessionName, Collection<String> allowedSynths) {
        if (networkServer.isListening()) {
            return;
        }
        configurationService.getProjectConfiguration();
        networkServer.setPassword(password);
        networkServer.setSessionName(sessionName);
        networkServer.setAllowedDevices(allowedSynths);
        log.info("Starting MIDI network server on port {}", port);
        try {
            networkServer.start(port);
            webSocketNetworkServer.start(settingsService.getSettings().getServer().getApiPort());
        } finally {
            if (networkServer.isListening()) {
                configuredPort = networkServer.getPort();
            }
        }
    }

    public synchronized void stop() {
        if (!networkServer.isListening()) {
            return;
        }
        log.info("Stopping MIDI network server");
        // Stop the protocol server first so every active WebSocket session receives CLOSE_SESSION
        // before the endpoint is detached, like the direct TCP clients.
        networkServer.stop();
        webSocketNetworkServer.stop();
    }

    public boolean isListening() {
        return networkServer.isListening();
    }

    public boolean isAuthenticationEnabled() {
        return networkServer.isAuthenticationEnabled();
    }

    public int getPort() {
        return networkServer.isListening() ? networkServer.getPort() : configuredPort;
    }

    /**
     * Advertise the direct SonoBus connection server endpoint to clients in session discovery.
     */
    public void setSonoBusPublicServer(String endpoint) {
        networkServer.setSonoBusPublicServer(endpoint);
    }

    /**
     * Advertise how clients must connect SonoBus in session discovery.
     */
    public void setSonoBusMode(SonoBusMode mode) {
        networkServer.setSonoBusMode(mode);
    }

    /**
     * Rebind the active network sessions after the MIDI ports or the device library changed.
     */
    public void refreshActiveSessions() {
        if (networkServer.isListening()) {
            networkServer.refreshSessions();
        }
    }

    @PreDestroy
    void shutdown() {
        stop();
    }
}
