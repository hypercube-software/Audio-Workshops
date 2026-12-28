package com.hypercube.mpm.app;

import com.hypercube.mpm.api.generated.model.ServerStatus;
import com.hypercube.mpm.api.generated.model.SonoBusStatus;
import com.hypercube.mpm.api.generated.model.SynthInfo;
import com.hypercube.mpm.api.generated.model.SynthList;
import com.hypercube.mpm.config.ConfigurationService;
import com.hypercube.mpm.config.RemoteAccessSettingsService;
import com.hypercube.mpm.config.ServerAccessMode;
import com.hypercube.mpm.config.ServerSettings;
import com.hypercube.mpm.config.SonoBusLaunchSettings;
import com.hypercube.workshop.midiworkshop.api.ports.remote.msg.SonoBusMode;
import com.hypercube.workshop.midiworkshop.api.sysex.library.MidiDeviceLibrary;
import com.hypercube.workshop.midiworkshop.api.sysex.library.device.MidiDeviceDefinition;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

/**
 * Coordinate the MPM MIDI network server and the official SonoBus application for the
 * server-side remote access feature. There is at most one {@link ManagedSession} at a time:
 * the manual menu action creates an {@code ALL} session, the control API creates a
 * {@code GRANTED} session limited to the synthesizers requested by the reservation, and stop
 * ends it. The client-side SonoBus launch is handled by {@link SonoBusClientService}.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RemoteAccessService {
    private final NetworkServerService networkServerService;
    private final SonoBusService sonoBusService;
    private final RemoteClientSessionService remoteClientSessionService;
    private final RemoteAccessSettingsService settingsService;
    private final ConfigurationService configurationService;
    private final MidiDeviceLibrary midiDeviceLibrary;
    @Autowired(required = false)
    private PublicIpResolver publicIpResolver;
    @Autowired(required = false)
    private SonoBusTunnelServerService tunnelServerService;

    private volatile ManagedSession session;
    private volatile String activeSonoBusEndpoint;
    private final List<Consumer<Integer>> sonoBusExitListeners = new CopyOnWriteArrayList<>();

    @PostConstruct
    void init() {
        sonoBusService.addExitListener(this::onSonoBusUnexpectedExit);
    }

    public void addSonoBusExitListener(Consumer<Integer> listener) {
        if (listener != null) {
            sonoBusExitListeners.add(listener);
        }
    }

    private synchronized void onSonoBusUnexpectedExit(int exitCode) {
        if (session == null && !networkServerService.isListening()) {
            return;
        }
        log.error("SonoBus server stopped unexpectedly (exit code {}), stopping remote access", exitCode);
        if (tunnelServerService != null) {
            tunnelServerService.stop();
        }
        networkServerService.stop();
        session = null;
        activeSonoBusEndpoint = null;
        sonoBusExitListeners.forEach(listener -> {
            try {
                listener.accept(exitCode);
            } catch (RuntimeException e) {
                log.warn("SonoBus server exit listener failed", e);
            }
        });
    }

    /**
     * Start a manual remote access session with the saved server configuration: every
     * synthesizer of the device library is reachable ({@code ALL} scope).
     */
    public synchronized ServerStatus start() {
        return start(settingsService.getSettings()
                .getServer()
                .copy());
    }

    /**
     * Start a manual remote access session with the supplied server configuration
     * ({@code ALL} scope).
     *
     * @throws RemoteAccessConflictException when a session is already running
     */
    public synchronized ServerStatus start(ServerSettings requested) {
        return startSession(requested, ManagedSessionScope.ALL, null);
    }

    /**
     * Start a scoped remote access session from the control API. Only the requested synthesizers
     * are reachable ({@code GRANTED} scope).
     *
     * @throws RemoteAccessConflictException when a session is already running
     */
    public synchronized ServerStatus startScoped(ServerSettings requested, List<String> grantedSynths) {
        return startSession(requested, ManagedSessionScope.GRANTED,
                grantedSynths == null ? null : List.copyOf(grantedSynths));
    }

    private ServerStatus startSession(ServerSettings requested, ManagedSessionScope scope, List<String> grantedSynths) {
        if (remoteClientSessionService.isConnected()) {
            throw new RemoteAccessConflictException("A client session is already running: stop the client before starting the server");
        }
        if (session != null || networkServerService.isListening() || sonoBusService.isRunning()) {
            throw new RemoteAccessConflictException("Remote access is already running");
        }
        configurationService.getProjectConfiguration();
        validate(requested);
        if (scope == ManagedSessionScope.GRANTED) {
            validateGrantedSynths(grantedSynths);
        }
        ServerSettings settings = requested.copy();
        Set<String> allowedDevices = scope == ManagedSessionScope.GRANTED ? new HashSet<>(grantedSynths) : null;
        boolean tunnel = settings.isLaunchSonoBus() && settings.isSonoBusTunnelEnabled();
        String sonoBusEndpoint = null;
        SonoBusMode sonoBusMode = SonoBusMode.DISABLED;
        if (settings.isLaunchSonoBus()) {
            if (tunnel) {
                sonoBusMode = SonoBusMode.TUNNEL;
            } else {
                sonoBusEndpoint = resolveSonoBusPublicServer(settings);
                if (sonoBusEndpoint == null) {
                    throw new IllegalStateException("Unable to determine the public SonoBus endpoint. "
                            + "Set server.sonoBusPublicHost or check the outbound HTTPS connection.");
                }
                settings.setSonoBusServerOverride(sonoBusEndpoint);
                sonoBusMode = SonoBusMode.DIRECT;
            }
        }
        try {
            networkServerService.setSonoBusPublicServer(sonoBusEndpoint);
            networkServerService.setSonoBusMode(sonoBusMode);
            networkServerService.configureTiming(settings);
            networkServerService.start(settings.getMpmPort(), settings.getPassword(), settings.getSessionName(), allowedDevices);
            if (settings.isLaunchSonoBus()) {
                sonoBusService.start(settings);
                verifyEmbeddedConnectionServer(settings);
            }
            if (tunnel) {
                if (tunnelServerService == null) {
                    throw new IllegalStateException("The SonoBus tunnel server is not available");
                }
                tunnelServerService.start(settings.getSessionName(), settings.getPassword());
            }
        } catch (RuntimeException e) {
            log.error("Unable to start remote access", e);
            if (tunnelServerService != null) {
                tunnelServerService.stop();
            }
            sonoBusService.stop();
            networkServerService.stop();
            networkServerService.setSonoBusPublicServer(null);
            networkServerService.setSonoBusMode(SonoBusMode.DISABLED);
            throw e;
        }
        session = new ManagedSession(settings.getSessionName(), settings.getPassword(), scope,
                scope == ManagedSessionScope.GRANTED ? grantedSynths : List.of());
        activeSonoBusEndpoint = sonoBusEndpoint;
        settingsService.mutate(root -> root.setServer(settings.copy()));
        log.info("Remote access started: scope {}, mode {}, MPM port {}, SonoBus session '{}', server {}, UDP port {}",
                scope, settings.getMode(), settings.getMpmPort(), settings.getSessionName(), settings.getSonoBusServer(),
                settings.getSonoBusUdpPort());
        return getStatus();
    }

    /**
     * Stop SonoBus (when MPM started it) and the MPM MIDI network server, ending the current
     * {@link ManagedSession}.
     */
    public synchronized ServerStatus stop() {
        if (tunnelServerService != null) {
            tunnelServerService.stop();
        }
        sonoBusService.stop();
        networkServerService.stop();
        networkServerService.setSonoBusPublicServer(null);
        networkServerService.setSonoBusMode(SonoBusMode.DISABLED);
        session = null;
        activeSonoBusEndpoint = null;
        log.info("Remote access stopped");
        return getStatus();
    }

    /**
     * Persist server settings edited in the JavaFX dialog without changing the running session.
     * A running {@link ManagedSession} is fixed until it is stopped and started again.
     */
    public synchronized ServerStatus updateSettings(ServerSettings requested) {
        validate(requested);
        settingsService.mutate(current -> current.setServer(requested.copy()));
        return getStatus();
    }

    public ManagedSession getSession() {
        return session;
    }

    public boolean isSessionActive() {
        return session != null && networkServerService.isListening();
    }

    public ServerStatus getStatus() {
        ServerSettings settings = settingsService.getSettings()
                .getServer();
        ManagedSession active = session;
        boolean running = networkServerService.isListening();
        ServerStatus status = new ServerStatus();
        status.setRunning(running);
        status.setPort(running ? networkServerService.getPort() : settings.getMpmPort());
        status.setApiPort(settings.getApiPort());
        status.setAuthenticationEnabled(running
                ? networkServerService.isAuthenticationEnabled()
                : active != null && active.password() != null && !active.password()
                        .isEmpty());
        status.setSessionName(active != null ? active.sessionName() : settings.getSessionName());
        status.setMode(toApiMode(settings.getMode()));
        status.setScope(active == null ? null : toApiScope(active.scope()));
        status.setGrantedSynths(active != null && active.isScoped() ? new ArrayList<>(active.grantedSynths()) : null);

        SonoBusStatus sonoBus = new SonoBusStatus();
        sonoBus.setEnabled(settings.isLaunchSonoBus());
        sonoBus.setRunning(sonoBusService.isRunning());
        sonoBus.setPid(sonoBusService.getPid());
        sonoBus.setUdpPort(settings.getSonoBusUdpPort());
        sonoBus.setHeadless(settings.isSonoBusHeadless());
        sonoBus.setSessionName(active != null ? active.sessionName() : settings.getSessionName());
        sonoBus.setServer(activeSonoBusEndpoint != null ? activeSonoBusEndpoint : settings.getSonoBusServer());
        sonoBus.setLastError(sonoBusService.getLastError());
        status.setSonoBus(sonoBus);
        return status;
    }

    /**
     * List the synthesizers of the device library. This reading is independent of any
     * {@link ManagedSession} and of the SonoBus process.
     */
    public SynthList listSynths() {
        configurationService.getProjectConfiguration();
        List<SynthInfo> synths = new ArrayList<>();
        for (MidiDeviceDefinition device : midiDeviceLibrary.getDevices()
                .values()) {
            if (device == null || device.getDeviceName() == null || device.getDeviceName()
                    .isBlank()) {
                continue;
            }
            SynthInfo info = new SynthInfo();
            info.setName(device.getDeviceName());
            info.setBrand(device.getBrand());
            info.setNetworkId(device.getDeviceNetworkId());
            info.setInputPort(device.getInputMidiDevice());
            info.setOutputPort(device.getOutputMidiDevice());
            synths.add(info);
        }
        synths.sort(Comparator.comparing(SynthInfo::getName, String.CASE_INSENSITIVE_ORDER));
        SynthList list = new SynthList();
        list.setSynths(synths);
        return list;
    }

    private com.hypercube.mpm.api.generated.model.ServerAccessMode toApiMode(ServerAccessMode mode) {
        ServerAccessMode value = mode == null ? ServerAccessMode.DIRECT : mode;
        return com.hypercube.mpm.api.generated.model.ServerAccessMode.valueOf(value.name());
    }

    private com.hypercube.mpm.api.generated.model.ManagedSessionScope toApiScope(ManagedSessionScope scope) {
        return switch (scope) {
            case ALL -> com.hypercube.mpm.api.generated.model.ManagedSessionScope.ALL;
            case GRANTED -> com.hypercube.mpm.api.generated.model.ManagedSessionScope.GRANTED;
        };
    }

    private void validateGrantedSynths(List<String> grantedSynths) {
        if (grantedSynths == null || grantedSynths.isEmpty()) {
            throw new IllegalArgumentException("grantedSynths is required and must contain at least one synthesizer");
        }
        if (grantedSynths.stream()
                .anyMatch(name -> name == null || name.isBlank())) {
            throw new IllegalArgumentException("grantedSynths cannot contain a blank name");
        }
        if (!midiDeviceLibrary.isLoaded()) {
            configurationService.getProjectConfiguration();
        }
        Set<String> known = midiDeviceLibrary.getDevices()
                .keySet();
        List<String> unknown = grantedSynths.stream()
                .filter(name -> !known.contains(name))
                .distinct()
                .toList();
        if (!unknown.isEmpty()) {
            throw new IllegalArgumentException("Unknown synthesizer(s): " + String.join(", ", unknown));
        }
    }

    private void validate(ServerSettings settings) {
        if (settings == null) {
            throw new IllegalArgumentException("The server configuration is required");
        }
        validatePort("mpmPort", settings.getMpmPort());
        if (settings.getMpmPort() > 65533) {
            throw new IllegalArgumentException("mpmPort must be at most 65533 so the control API port (mpmPort + 1) and the SonoBus UDP port (mpmPort + 2) stay valid");
        }
        validatePort("apiPort", settings.getApiPort());
        validatePort("sonoBusUdpPort", settings.getSonoBusUdpPort());
        if (settings.getSessionName() == null || settings.getSessionName()
                .isBlank()) {
            throw new IllegalArgumentException("The SonoBus session name is required");
        }
        if (settings.getSonoBusUsername() == null || settings.getSonoBusUsername()
                .isBlank()) {
            throw new IllegalArgumentException("The SonoBus user name is required");
        }
        if (settings.getMode() == null) {
            throw new IllegalArgumentException("The server access mode is required");
        }
        String sonoBusServer = settings.getSonoBusServer();
        if (sonoBusServer == null || sonoBusServer.isBlank()) {
            throw new IllegalArgumentException("The SonoBus connection server is required");
        }
        parseEndpoint(sonoBusServer);
        if (settings.isLaunchSonoBus()) {
            if (settings.isSonoBusHeadless()) {
                throw new IllegalArgumentException(
                        "The SonoBus embedded connection server requires SonoBus to run non-headless (disable headless mode)");
            }
            if (settings.getMode() == ServerAccessMode.DIRECT
                    && (settings.getMpmHost() == null || settings.getMpmHost()
                            .isBlank())) {
                throw new IllegalArgumentException(
                        "The MPM server host is required in DIRECT mode so the embedded connection server advertises a reachable address");
            }
        }
    }

    private void verifyEmbeddedConnectionServer(ServerSettings settings) {
        if (!settings.isLaunchSonoBus()) {
            return;
        }
        // The embedded AOO server always listens on 0.0.0.0:10999 in the local SonoBus process.
        ServerEndpoint embeddedEndpoint = parseEndpoint(SonoBusLaunchSettings.PRIVATE_LOCAL_SONOBUS_SERVER);
        if (!waitForEmbeddedConnectionServer(embeddedEndpoint, 5000)) {
            throw new IllegalStateException("SonoBus embedded connection server is not listening on "
                    + embeddedEndpoint.host() + ":" + embeddedEndpoint.port()
                    + ". SonoBus must run non-headless with its embedded server enabled.");
        }
        // SonoBus loads the setup file shortly after starting the initial connection: check
        // that the embedded server is still listening once the setup has been applied.
        try {
            Thread.sleep(750);
        } catch (InterruptedException e) {
            Thread.currentThread()
                    .interrupt();
        }
        if (!isEmbeddedConnectionServerListening(embeddedEndpoint)) {
            throw new IllegalStateException("SonoBus embedded connection server stopped listening on "
                    + embeddedEndpoint.host() + ":" + embeddedEndpoint.port()
                    + " after loading its setup. Keep the SonoBus UDP port aligned with the current SonoBus settings.");
        }
        if (settings.isSonoBusTunnelEnabled()) {
            // Full WebSocket tunnel: SonoBus connects locally to the embedded server and every peer
            // exchange goes through the MPM tunnel, so no public host or NAT loopback is used.
            log.info("SonoBus embedded connection server is listening on {}:{} (local, WebSocket tunnel enabled)",
                    embeddedEndpoint.host(), embeddedEndpoint.port());
            return;
        }
        // The server SonoBus connects to its own embedded server through the public MPM host.
        // This requires TCP/UDP NAT loopback (hairpin) on the router: fail fast with a clear message
        // when the public endpoint cannot be reached from the server itself.
        ServerEndpoint serverEndpoint = parseEndpoint(settings.getSonoBusServer());
        if (!isEmbeddedConnectionServerListening(serverEndpoint)) {
            throw new IllegalStateException("SonoBus cannot reach its embedded connection server through "
                    + settings.getSonoBusServer()
                    + ". Check that the MPM server host is correct and that the router supports NAT loopback (hairpin).");
        }
        log.info("SonoBus embedded connection server is listening on {}:{}, reached through {}",
                embeddedEndpoint.host(), embeddedEndpoint.port(), settings.getSonoBusServer());
    }

    private boolean waitForEmbeddedConnectionServer(ServerEndpoint endpoint, long timeoutMs) {
        long deadline = System.currentTimeMillis() + timeoutMs;
        while (System.currentTimeMillis() < deadline) {
            if (isEmbeddedConnectionServerListening(endpoint)) {
                return true;
            }
            try {
                Thread.sleep(150);
            } catch (InterruptedException e) {
                Thread.currentThread()
                        .interrupt();
                return false;
            }
        }
        return false;
    }

    private boolean isEmbeddedConnectionServerListening(ServerEndpoint endpoint) {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(endpoint.host(), endpoint.port()), 200);
            return true;
        } catch (IOException ignored) {
            return false;
        }
    }

    private ServerEndpoint parseEndpoint(String value) {
        String host = value;
        int port = 10999;
        int separator = value.lastIndexOf(':');
        if (separator > 0) {
            host = value.substring(0, separator);
            String portText = value.substring(separator + 1);
            try {
                port = Integer.parseInt(portText);
            } catch (NumberFormatException e) {
                throw new IllegalArgumentException("Invalid SonoBus connection server port: " + value);
            }
            if (port < 1 || port > 65535) {
                throw new IllegalArgumentException("Invalid SonoBus connection server port: " + value);
            }
        }
        return new ServerEndpoint(host.trim(), port);
    }

    private void validatePort(String name, int port) {
        if (port < 1 || port > 65535) {
            throw new IllegalArgumentException(name + " must be between 1 and 65535");
        }
    }

    /**
     * Direct SonoBus endpoint sent to clients in SESSION_CONFIG. Only applicable when SonoBus is
     * launched and not tunnelled.
     */
    private String resolveSonoBusPublicServer(ServerSettings settings) {
        if (!settings.isLaunchSonoBus()
                || settings.isSonoBusTunnelEnabled()
                || publicIpResolver == null) {
            return null;
        }
        return publicIpResolver.resolveEndpoint(settings)
                .orElse(null);
    }

    private record ServerEndpoint(String host, int port) {
    }
}
