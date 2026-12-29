package com.hypercube.mpm.app;

import com.hypercube.mpm.app.websocket.MpmWebSocketEndpoint;
import com.hypercube.mpm.app.websocket.MpmWebSocketHub;
import com.hypercube.mpm.config.ClientSettings;
import com.hypercube.mpm.config.ConfigurationService;
import com.hypercube.mpm.config.ProjectConfiguration;
import com.hypercube.mpm.model.MainModel;
import com.hypercube.workshop.midiworkshop.api.MidiPortsManager;
import com.hypercube.workshop.midiworkshop.api.ports.remote.msg.SonoBusMode;
import com.hypercube.workshop.midiworkshop.api.ports.remote.client.NetworkClientCredentials;
import com.hypercube.workshop.midiworkshop.api.ports.remote.client.NetworkMidiOutPort;
import com.hypercube.workshop.midiworkshop.api.ports.remote.client.NetworkPlayoutDelayListener;
import com.hypercube.workshop.midiworkshop.api.ports.remote.client.NetworkSessionCloseListener;
import com.hypercube.workshop.midiworkshop.api.ports.remote.client.transport.RemoteTransportMode;
import com.hypercube.workshop.midiworkshop.api.ports.remote.client.transport.RemoteTransportRegistry;
import com.hypercube.workshop.midiworkshop.api.ports.remote.websocket.MidiWebSocketClientFactory;
import com.hypercube.workshop.midiworkshop.api.ports.remote.msg.SessionConfigNetworkMessage;
import com.hypercube.workshop.midiworkshop.api.sysex.library.MidiDeviceLibrary;
import com.hypercube.workshop.midiworkshop.api.sysex.library.device.MidiDeviceDefinition;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

/**
 * Client-side remote synthesizer activation.
 * <p>When a client starts a remote session, it queries the MPM server for the list of
 * synthesizers granted to it ({@link SessionConfigNetworkMessage}). Each name found in the local
 * device library has its MIDI ports overridden <em>in memory only</em> to target the remote MPM
 * server, even when the client owns the same synthesizer and configured it locally. Unknown
 * devices are logged and ignored. On disconnect or application shutdown the original local
 * definitions are restored.</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RemoteClientSessionService {
    private final ConfigurationService configurationService;
    private final MidiPortsRefreshService midiPortsRefreshService;
    private final NetworkSessionQueryClient queryClient;
    /**
     * Optional WebSocket client adapter supplied by the host application (Spring WebSocket in MPM).
     */
    @Autowired(required = false)
    private MidiWebSocketClientFactory webSocketClientFactory;
    @Autowired(required = false)
    private MpmWebSocketHub webSocketHub;
    @Autowired(required = false)
    private SonoBusTunnelClientService tunnelClientService;

    private final Map<String, DeviceOverride> overrides = new LinkedHashMap<>();
    private final List<Consumer<String>> gracefulCloseListeners = new CopyOnWriteArrayList<>();
    private final NetworkSessionCloseListener networkCloseListener = this::onNetworkSessionClosedByServer;
    private final Object delayLock = new Object();
    private final Map<String, Long> remoteSessionDelays = new HashMap<>();
    private final NetworkPlayoutDelayListener playoutDelayListener = new NetworkPlayoutDelayListener() {
        @Override
        public void onPlayoutDelay(String definition, long delayMs) {
            onRemotePlayoutDelay(definition, delayMs);
        }

        @Override
        public void onSessionClosed(String definition) {
            onRemoteSessionClosed(definition);
        }
    };
    private boolean gracefulCloseNotified;
    private URI retainedEndpoint;
    private boolean tunnelActive;
    private MainModel model;

    private record DeviceOverride(MidiDeviceDefinition device, String inputMidiDevice, String outputMidiDevice,
                                  String remotePassword, String remoteDefinition) {
    }

    @PostConstruct
    void init() {
        NetworkMidiOutPort.addGracefulCloseListener(networkCloseListener);
        NetworkMidiOutPort.addPlayoutDelayListener(playoutDelayListener);
    }

    void onRemotePlayoutDelay(String definition, long delayMs) {
        synchronized (delayLock) {
            remoteSessionDelays.put(definition, delayMs);
            updatePlayoutDelayInfo();
        }
    }

    void onRemoteSessionClosed(String definition) {
        synchronized (delayLock) {
            remoteSessionDelays.remove(definition);
            updatePlayoutDelayInfo();
        }
    }

    private void updatePlayoutDelayInfo() {
        long delayMs = remoteSessionDelays.values()
                .stream()
                .mapToLong(Long::longValue)
                .max()
                .orElse(-1L);
        if (model == null) {
            model = MainModel.getObservableInstance();
        }
        model.setPlayoutDelayInfo(delayMs >= 0L ? delayMs + " ms" : "");
    }

    /**
     * Register a listener called when the server gracefully closes the remote session.
     * <p>The listener is invoked on the network thread; UI listeners must dispatch to the
     * JavaFX thread before touching the model or showing a dialog.</p>
     */
    public void addGracefulCloseListener(Consumer<String> listener) {
        if (listener != null) {
            gracefulCloseListeners.add(listener);
        }
    }

    /**
     * Query the MPM server and activate the granted synthesizers as remote devices.
     *
     * @return the names of the local devices actually activated
     */
    public synchronized List<String> connect(ClientSettings settings) {
        validate(settings);
        // Drop a previous remote session before querying a new one.
        disconnect();
        gracefulCloseNotified = false;
        RemoteTransportRegistry.configure(settings.getTransport(), webSocketClientFactory,
                settings.getWebSocketPath(), settings.isWebSocketTls());
        boolean webSocket = settings.getTransport() == RemoteTransportMode.WEB;
        String wsHost = settings.getWebSocketHost();
        String host = (webSocket && wsHost != null && !wsHost.isBlank() ? wsHost : settings.getMpmHost())
                .trim();
        int port = webSocket ? settings.getWebSocketPort() : settings.getMpmPort();
        String sessionName = settings.getSessionName()
                .trim();
        String password = settings.getPassword() == null ? "" : settings.getPassword();
        try {
            if (webSocket && webSocketHub != null) {
                URI endpoint = MpmWebSocketEndpoint.from(settings);
                webSocketHub.retain(endpoint);
                retainedEndpoint = endpoint;
            }
            SessionConfigNetworkMessage response = queryClient.query(host, port, sessionName, password);
            if (!response.isOk()) {
                String reason = response.getErrorMessage() == null ? response.getStatus()
                        .name() : response.getErrorMessage();
                throw new RemoteSessionException("The MPM server refused the remote session (%s): %s".formatted(response.getStatus(), reason));
            }
            SonoBusMode sonoBusMode = response.getSonoBusMode() == null
                    ? SonoBusMode.DISABLED
                    : response.getSonoBusMode();
            boolean tunnelled = sonoBusMode == SonoBusMode.TUNNEL;
            if (tunnelled && !webSocket) {
                throw new RemoteSessionException("SonoBus is tunnelled by the MPM server: use the WEB connection mode to reach it.");
            }
            applySonoBusFromServer(settings, response, sonoBusMode);
            if (tunnelled) {
                if (tunnelClientService == null) {
                    throw new RemoteSessionException("The SonoBus tunnel client is not available");
                }
                validateTunnel(settings);
            }
            ProjectConfiguration project = configurationService.getProjectConfiguration();
            MidiDeviceLibrary library = project.getMidiDeviceLibrary();
            MidiPortsManager portsManager = project.getMidiPortsManager();
            List<String> activated = new ArrayList<>();
            for (String deviceName : new LinkedHashSet<>(response.getDevices())) {
                MidiDeviceDefinition device = library.getDevice(deviceName)
                        .orElse(null);
                if (device == null) {
                    log.warn("Remote synthesizer '{}' is not in the local device library, ignored", deviceName);
                    continue;
                }
                String definition = NetworkMidiOutPort.remoteDefinition(host, port, device.getDeviceName());
                overrides.put(device.getDeviceName(), new DeviceOverride(device,
                        device.getInputMidiDevice(), device.getOutputMidiDevice(), device.getRemotePassword(), definition));
                device.setInputMidiDevice(definition);
                device.setOutputMidiDevice(definition);
                device.setRemotePassword(password);
                NetworkClientCredentials.setPassword(definition, password);
                // Drop any cached port built with previous credentials.
                portsManager.closeOutput(definition);
                activated.add(device.getDeviceName());
                log.info("Remote synthesizer '{}' activated on {} (local MIDI ports ignored)", device.getDeviceName(), definition);
            }
            if (tunnelled) {
                tunnelClientService.start(settings);
                tunnelActive = true;
            }
            if (!overrides.isEmpty()) {
                midiPortsRefreshService.refreshLibraryState();
            }
            log.info("Remote session '{}' active on {}:{} with {} device(s), SonoBus mode {}, server '{}'",
                    sessionName, host, port, activated.size(), sonoBusMode, settings.getSonoBusServer());
            return List.copyOf(activated);
        } catch (RuntimeException e) {
            disconnectInternal(true);
            throw e;
        }
    }

    /**
     * Close the remote session and restore the original local device definitions.
     */
    public synchronized void disconnect() {
        disconnectInternal(true);
    }

    private void disconnectInternal(boolean refreshUi) {
        if (tunnelActive && tunnelClientService != null) {
            try {
                tunnelClientService.stop();
            } catch (RuntimeException e) {
                log.warn("Unable to stop the SonoBus tunnel client", e);
            }
            tunnelActive = false;
        }
        URI endpoint = retainedEndpoint;
        retainedEndpoint = null;
        if (endpoint != null && webSocketHub != null) {
            try {
                webSocketHub.release(endpoint);
            } catch (RuntimeException e) {
                log.warn("Unable to release the shared MPM WebSocket", e);
            }
        }
        if (overrides.isEmpty()) {
            return;
        }
        ProjectConfiguration project = configurationService.getProjectConfiguration();
        MidiPortsManager portsManager = project.getMidiPortsManager();
        for (DeviceOverride override : overrides.values()) {
            NetworkClientCredentials.setPassword(override.remoteDefinition(), null);
            portsManager.closeOutput(override.remoteDefinition());
            override.device()
                    .setInputMidiDevice(override.inputMidiDevice());
            override.device()
                    .setOutputMidiDevice(override.outputMidiDevice());
            override.device()
                    .setRemotePassword(override.remotePassword());
        }
        overrides.clear();
        synchronized (delayLock) {
            remoteSessionDelays.clear();
        }
        if (refreshUi) {
            midiPortsRefreshService.refreshLibraryState();
        }
        log.info("Remote session closed, local MIDI ports restored");
    }

    public synchronized boolean isConnected() {
        return !overrides.isEmpty() || tunnelActive || retainedEndpoint != null;
    }

    /**
     * @return true when the device is currently overridden by the active remote session
     */
    public synchronized boolean isRemoteDeviceLocked(String deviceName) {
        return deviceName != null && overrides.containsKey(deviceName);
    }

    public synchronized List<String> getActiveRemoteDevices() {
        return List.copyOf(overrides.keySet());
    }

    /**
     * Handle a graceful close message received by one of the remote device channels.
     * <p>The server sends one close message per active remote channel; only the first one
     * triggers the session-wide notification.</p>
     */
    synchronized void onNetworkSessionClosedByServer(String definition) {
        boolean active = overrides.values()
                .stream()
                .anyMatch(override -> override.remoteDefinition()
                        .equals(definition));
        if (!active || gracefulCloseNotified) {
            return;
        }
        gracefulCloseNotified = true;
        log.info("Remote session closed gracefully by the server ({})", definition);
        List<Consumer<String>> listeners = List.copyOf(gracefulCloseListeners);
        listeners.forEach(listener -> {
            try {
                listener.accept(definition);
            } catch (RuntimeException e) {
                log.warn("Graceful close listener failed", e);
            }
        });
    }

    /**
     * Apply the SonoBus connection mode and direct endpoint advertised by the MPM server to the
     * caller's runtime settings copy only; they are never persisted.
     */
    private void applySonoBusFromServer(ClientSettings settings, SessionConfigNetworkMessage response,
                                        SonoBusMode sonoBusMode) {
        switch (sonoBusMode) {
            case TUNNEL -> {
                settings.setSonoBusConnectionMode(SonoBusMode.TUNNEL);
                // Never fall back to the server direct endpoint in tunnel mode.
                settings.setSonoBusServerOverride("");
            }
            case DIRECT -> {
                String endpoint = response.getSonoBusServer();
                if (endpoint == null || endpoint.isBlank()) {
                    throw new RemoteSessionException("The MPM server did not advertise a SonoBus endpoint for this direct session.");
                }
                settings.setSonoBusConnectionMode(SonoBusMode.DIRECT);
                settings.setSonoBusServerOverride(endpoint.trim());
                log.info("Using SonoBus connection server advertised by MPM server: {}", endpoint);
            }
            case DISABLED -> {
                settings.setSonoBusConnectionMode(SonoBusMode.DISABLED);
                settings.setSonoBusServerOverride("");
            }
        }
    }

    private void validate(ClientSettings settings) {
        if (settings == null) {
            throw new IllegalArgumentException("The client configuration is required");
        }
        boolean webSocket = settings.getTransport() == RemoteTransportMode.WEB;
        boolean hasHost = settings.getMpmHost() != null && !settings.getMpmHost()
                .isBlank();
        boolean hasWebSocketHost = settings.getWebSocketHost() != null && !settings.getWebSocketHost()
                .isBlank();
        if (!hasHost && !(webSocket && hasWebSocketHost)) {
            throw new IllegalArgumentException("The MPM server host is required");
        }
        if (settings.getMpmPort() < 1 || settings.getMpmPort() > 65535) {
            throw new IllegalArgumentException("The MPM server port must be between 1 and 65535");
        }
        if (webSocket && (settings.getWebSocketPort() < 1 || settings.getWebSocketPort() > 65535)) {
            throw new IllegalArgumentException("The MPM WebSocket port must be between 1 and 65535");
        }
        if (settings.getSessionName() == null || settings.getSessionName()
                .isBlank()) {
            throw new IllegalArgumentException("The session name is required");
        }
    }

    private void validateTunnel(ClientSettings settings) {
        int localPort = settings.getSonoBusTunnelLocalPort();
        int peerPort = settings.getSonoBusTunnelPeerPort();
        int maxPeerPorts = settings.getSonoBusTunnelMaxPeerPorts();
        if (localPort < 1 || localPort > 65535) {
            throw new IllegalArgumentException("sonoBusTunnelLocalPort must be between 1 and 65535");
        }
        if (peerPort < 1 || peerPort > 65535) {
            throw new IllegalArgumentException("sonoBusTunnelPeerPort must be between 1 and 65535");
        }
        if (maxPeerPorts < 1 || maxPeerPorts > 1024) {
            throw new IllegalArgumentException("sonoBusTunnelMaxPeerPorts must be between 1 and 1024");
        }
        long lastPeerPort = (long) peerPort + maxPeerPorts - 1;
        if (lastPeerPort >= 65535) {
            throw new IllegalArgumentException("The SonoBus tunnel peer port range must leave room for the client SonoBus UDP port");
        }
        if (settings.getSonoBusTunnelAdvertiseHost() == null || settings.getSonoBusTunnelAdvertiseHost()
                .isBlank()) {
            throw new IllegalArgumentException("sonoBusTunnelAdvertiseHost is required");
        }
        int mpmPort = settings.getMpmPort();
        int sonoBusUdpPort = settings.getSonoBusUdpPort();
        if (localPort == mpmPort || localPort == sonoBusUdpPort) {
            throw new IllegalArgumentException("sonoBusTunnelLocalPort must not collide with the MPM port or the SonoBus UDP port");
        }
        if (sonoBusUdpPort == mpmPort) {
            throw new IllegalArgumentException("The client SonoBus UDP port must not collide with the MPM port");
        }
        if (containsPort(peerPort, maxPeerPorts, mpmPort)
                || containsPort(peerPort, maxPeerPorts, sonoBusUdpPort)
                || containsPort(peerPort, maxPeerPorts, localPort)) {
            throw new IllegalArgumentException("The SonoBus tunnel peer port range must not collide with the MPM port, the SonoBus UDP port or the local tunnel port");
        }
    }

    private static boolean containsPort(int start, int count, int port) {
        return port >= start && port < (long) start + count;
    }

    @PreDestroy
    void shutdown() {
        NetworkMidiOutPort.removeGracefulCloseListener(networkCloseListener);
        NetworkMidiOutPort.removePlayoutDelayListener(playoutDelayListener);
        RemoteTransportRegistry.reset();
        // Do not refresh the JavaFX model while the Spring context is closing: controllers and
        // cells can no longer be created at that point.
        disconnectInternal(false);
    }
}
