package com.hypercube.mpm.app;

import com.hypercube.mpm.config.ClientSettings;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

/**
 * Start and stop SonoBus alone on the client side, using the {@code client} configuration
 * section. This does not start the MPM MIDI network server or the control API.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SonoBusClientService {
    private final SonoBusSetupBuilder setupBuilder;
    private SonoBusService process;
    private final List<Consumer<Integer>> exitListeners = new CopyOnWriteArrayList<>();

    @PostConstruct
    void init() {
        process = new SonoBusService(setupBuilder, true);
        process.addExitListener(code -> exitListeners.forEach(listener -> listener.accept(code)));
    }

    public void addExitListener(Consumer<Integer> listener) {
        if (listener != null) {
            exitListeners.add(listener);
        }
    }

    public synchronized void start(ClientSettings requested) {
        validate(requested);
        ClientSettings settings = requested.copy();
        settings.setSonoBusServer(settings.resolveSonoBusServer());
        process.start(settings);
        log.info("SonoBus client started: session '{}', server {}, UDP port {}",
                settings.getSessionName(), settings.getSonoBusServer(), settings.getSonoBusUdpPort());
    }

    public synchronized void stop() {
        if (process != null) {
            process.stop();
        }
    }

    public boolean isRunning() {
        return process != null && process.isRunning();
    }

    public Long getPid() {
        return process == null ? null : process.getPid();
    }

    public String getLastError() {
        return process == null ? null : process.getLastError();
    }

    private void validate(ClientSettings settings) {
        if (settings == null) {
            throw new IllegalArgumentException("The client configuration is required");
        }
        if (settings.getMpmHost() == null || settings.getMpmHost()
                .isBlank()) {
            throw new IllegalArgumentException("The MPM server host is required");
        }
        if (settings.getMpmPort() < 1 || settings.getMpmPort() > 65535) {
            throw new IllegalArgumentException("The MPM server port must be between 1 and 65535");
        }
        if (settings.getSessionName() == null || settings.getSessionName()
                .isBlank()) {
            throw new IllegalArgumentException("The SonoBus session name is required");
        }
        String sonoBusServer = settings.resolveSonoBusServer();
        if (sonoBusServer.isBlank()) {
            throw new IllegalArgumentException("The SonoBus connection server is required");
        }
        validateServer(sonoBusServer);
        if (settings.getSonoBusUsername() == null || settings.getSonoBusUsername()
                .isBlank()) {
            throw new IllegalArgumentException("The SonoBus user name is required");
        }
        if (settings.getSonoBusUdpPort() < 1 || settings.getSonoBusUdpPort() > 65535) {
            throw new IllegalArgumentException("sonoBusUdpPort must be between 1 and 65535");
        }
    }

    private void validateServer(String value) {
        int separator = value.lastIndexOf(':');
        if (separator < 0) {
            return;
        }
        String host = value.substring(0, separator);
        String portText = value.substring(separator + 1);
        if (host.isBlank()) {
            throw new IllegalArgumentException("Invalid SonoBus connection server: " + value);
        }
        try {
            int port = Integer.parseInt(portText);
            if (port < 1 || port > 65535) {
                throw new IllegalArgumentException("Invalid SonoBus connection server port: " + value);
            }
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Invalid SonoBus connection server port: " + value);
        }
    }

    @PreDestroy
    void shutdown() {
        stop();
    }
}
