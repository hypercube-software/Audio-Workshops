package com.hypercube.mpm.app;

import com.hypercube.mpm.config.ConfigurationService;
import com.hypercube.mpm.model.MainModel;
import com.hypercube.workshop.midiworkshop.api.ports.remote.server.NetworkServer;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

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
    private final ConfigurationService configurationService;
    private final MainModel model = MainModel.getObservableInstance();
    @Getter
    @Value("${midi.server.port:10192}")
    private int port;

    @PostConstruct
    void init() {
        networkServer.addListeningListener(model::setServerListening);
    }

    /**
     * Start listening on the configured port. The project configuration is loaded first so the
     * server uses the same MIDI ports and device library as the main window.
     *
     * @throws RuntimeException when the port cannot be bound
     */
    public synchronized void start() {
        if (networkServer.isListening()) {
            return;
        }
        configurationService.getProjectConfiguration();
        log.info("Starting MIDI network server on port {}", port);
        networkServer.start(port);
    }

    public synchronized void stop() {
        if (!networkServer.isListening()) {
            return;
        }
        log.info("Stopping MIDI network server");
        networkServer.stop();
    }

    public boolean isListening() {
        return networkServer.isListening();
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
