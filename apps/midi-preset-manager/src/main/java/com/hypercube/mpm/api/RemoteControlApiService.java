package com.hypercube.mpm.api;

import com.hypercube.mpm.config.RemoteAccessSettings;
import com.hypercube.mpm.config.RemoteAccessSettingsService;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.catalina.Context;
import org.apache.catalina.connector.Connector;
import org.apache.catalina.startup.Tomcat;
import org.apache.tomcat.websocket.server.WsSci;
import org.springframework.context.ApplicationContext;
import org.springframework.stereotype.Service;
import org.springframework.web.context.support.AnnotationConfigWebApplicationContext;
import org.springframework.web.servlet.DispatcherServlet;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.stream.Stream;

/**
 * Embedded HTTP server of the remote control API.
 * <p>The API is started when MPM starts, before the MIDI network server, so a third-party
 * application can start and stop remote access at any time.</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RemoteControlApiService {
    private final RemoteAccessSettingsService settingsService;
    private final ApplicationContext applicationContext;

    private Tomcat tomcat;
    private AnnotationConfigWebApplicationContext webContext;
    private Path baseDir;
    private int boundPort;
    private int configuredPort;
    private String lastError;

    @PostConstruct
    void init() {
        try {
            start();
        } catch (RuntimeException e) {
            lastError = e.getMessage();
            log.error("Unable to start the MPM remote control API", e);
        }
    }

    /**
     * Start the HTTP API with the configured port and bind address.
     */
    public synchronized void start() {
        if (tomcat != null) {
            return;
        }
        RemoteAccessSettings settings = settingsService.getSettings();
        // A null bind address makes Tomcat listen on all network interfaces.
        start(settings.getServer()
                .getApiPort(), null);
    }

    /**
     * Start the HTTP API on an explicit port and bind address.
     *
     * @return the bound TCP port (useful with port 0 in tests)
     */
    public synchronized int start(int port, String bindAddress) {
        if (tomcat != null) {
            return boundPort;
        }
        configuredPort = port;
        try {
            baseDir = Files.createTempDirectory("mpm-api-");
            Tomcat server = new Tomcat();
            server.setBaseDir(baseDir.toString());
            server.setPort(port);
            server.getHost()
                    .setAppBase(baseDir.toString());
            server.getHost()
                    .setAutoDeploy(false);
            server.getHost()
                    .setDeployOnStartup(false);
            Connector connector = server.getConnector();
            connector.setPort(port);
            // Audio tunnel frames are latency sensitive: do not let Nagle delay small frames.
            connector.setProperty("tcpNoDelay", "true");
            if (bindAddress != null && !bindAddress.isBlank()) {
                connector.setProperty("address", bindAddress);
            }

            AnnotationConfigWebApplicationContext child = new AnnotationConfigWebApplicationContext();
            child.setParent(applicationContext);
            child.register(RemoteControlWebConfig.class, RemoteControlApiController.class);

            DispatcherServlet servlet = new DispatcherServlet(child);
            Context context = server.addContext("", baseDir.toString());
            context.addServletContainerInitializer(new WsSci(), null);
            if (context.getServletContext() != null) {
                child.setServletContext(context.getServletContext());
            }
            var wrapper = Tomcat.addServlet(context, "dispatcher", servlet);
            wrapper.setLoadOnStartup(1);
            context.addServletMappingDecoded("/*", "dispatcher");

            tomcat = server;
            webContext = child;
            server.start();
            boundPort = connector.getLocalPort();
            lastError = null;
            log.info("MPM remote control API listening on port {} on all interfaces", boundPort);
            return boundPort;
        } catch (Exception e) {
            lastError = e.getMessage();
            cleanup();
            throw new IllegalStateException("Unable to start the MPM remote control API on port " + port + ": " + e.getMessage(), e);
        }
    }

    /**
     * Restart the API when its port or bind address changed in the settings.
     */
    public synchronized void restartIfChanged() {
        RemoteAccessSettings settings = settingsService.getSettings();
        if (tomcat != null && configuredPort == settings.getServer()
                .getApiPort()) {
            return;
        }
        stop();
        start();
    }

    public synchronized void stop() {
        if (tomcat == null) {
            cleanup();
            return;
        }
        log.info("Stopping MPM remote control API");
        cleanup();
    }

    public synchronized boolean isRunning() {
        return tomcat != null;
    }

    public synchronized int getPort() {
        return tomcat != null ? boundPort : configuredPort;
    }

    public String getLastError() {
        return lastError;
    }

    private void cleanup() {
        Tomcat server = tomcat;
        tomcat = null;
        if (server != null) {
            try {
                server.stop();
            } catch (Exception e) {
                log.debug("Error stopping the remote control API", e);
            }
            try {
                server.destroy();
            } catch (Exception e) {
                log.debug("Error destroying the remote control API", e);
            }
        }
        AnnotationConfigWebApplicationContext context = webContext;
        webContext = null;
        if (context != null) {
            try {
                context.close();
            } catch (RuntimeException e) {
                log.debug("Error closing the remote control web context", e);
            }
        }
        Path dir = baseDir;
        baseDir = null;
        if (dir != null) {
            try (Stream<Path> paths = Files.walk(dir)) {
                paths.sorted(Comparator.reverseOrder())
                        .forEach(path -> {
                            try {
                                Files.deleteIfExists(path);
                            } catch (IOException ignored) {
                            }
                        });
            } catch (IOException ignored) {
            }
        }
    }

    @PreDestroy
    void shutdown() {
        stop();
    }
}
