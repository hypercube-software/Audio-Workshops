package com.hypercube.mpm.javafx.widgets.dialog.client;

import com.hypercube.mpm.config.ClientSettings;
import com.hypercube.mpm.config.SonoBusClientMode;
import com.hypercube.mpm.config.SonoBusJitterProfile;
import com.hypercube.mpm.config.SonoBusLaunchSettings;
import com.hypercube.mpm.config.SonoBusServerMode;
import com.hypercube.workshop.midiworkshop.api.ports.remote.client.transport.RemoteTransportMode;
import lombok.Getter;
import lombok.Setter;

import java.util.Optional;

/**
 * State of the client settings dialog. The SonoBus UDP port and connection server are derived
 * from the MPM server host and port.
 */
@Getter
@Setter
public class ClientSettingsModel {
    public static final int MAX_MPM_PORT = 65533;

    private boolean invalid = true;
    private String errorMessage = "MPM server host is required.";
    private String mpmHost = "";
    private int mpmPort = 10192;
    private RemoteTransportMode transport = RemoteTransportMode.DIRECT;
    private String webSocketHost = "";
    private int webSocketPort = 443;
    private String webSocketPath = "/mpm";
    private boolean webSocketTls = true;
    private String sessionName = "";
    private String password = "";
    private SonoBusClientMode sonoBusMode = SonoBusClientMode.STANDALONE;
    private SonoBusJitterProfile sonoBusJitterProfile = SonoBusJitterProfile.LIVE;
    /**
     * Derived flag used by the dialog to disable the standalone SonoBus fields in VST mode.
     */
    private boolean vstMode;
    /**
     * Derived flag used by the dialog to disable the standalone SonoBus fields in VST mode.
     */
    private boolean standaloneMode = true;
    private String sonoBusServer = SonoBusLaunchSettings.PUBLIC_SONOBUS_SERVER;
    private SonoBusServerMode sonoBusServerMode = SonoBusServerMode.PUBLIC;
    private int sonoBusTunnelPeerPort = 12001;
    private int sonoBusTunnelMaxPeerPorts = 32;
    private String sonoBusUsername = "MPM Client";
    private boolean sonoBusHeadless = true;
    private int sonoBusUdpPort = 10194;
    private String sonoBusExecutable = "";

    public static ClientSettingsModel fromSettings(ClientSettings settings) {
        ClientSettingsModel model = new ClientSettingsModel();
        model.mpmHost = settings.getMpmHost() == null ? "" : settings.getMpmHost();
        model.mpmPort = settings.getMpmPort();
        model.transport = settings.getTransport() == null ? RemoteTransportMode.DIRECT : settings.getTransport();
        model.webSocketHost = settings.getWebSocketHost() == null ? "" : settings.getWebSocketHost();
        model.webSocketPort = settings.getWebSocketPort();
        model.webSocketPath = settings.getWebSocketPath() == null ? "/mpm" : settings.getWebSocketPath();
        model.webSocketTls = settings.isWebSocketTls();
        model.sessionName = settings.getSessionName() == null ? "" : settings.getSessionName();
        model.password = settings.getPassword() == null ? "" : settings.getPassword();
        model.sonoBusMode = settings.getSonoBusMode() == null
                ? SonoBusClientMode.STANDALONE
                : settings.getSonoBusMode();
        model.sonoBusJitterProfile = settings.getSonoBusJitterProfile() == null
                ? SonoBusJitterProfile.LIVE
                : settings.getSonoBusJitterProfile();
        model.vstMode = model.sonoBusMode == SonoBusClientMode.VST;
        model.standaloneMode = !model.vstMode;
        model.sonoBusServerMode = settings.getSonoBusServerMode() == null
                ? SonoBusServerMode.PUBLIC
                : settings.getSonoBusServerMode();
        model.sonoBusServer = settings.getSonoBusServer() == null ? "" : settings.getSonoBusServer();
        model.sonoBusUsername = settings.getSonoBusUsername() == null ? "" : settings.getSonoBusUsername();
        model.sonoBusHeadless = settings.isSonoBusHeadless();
        model.sonoBusUdpPort = settings.getSonoBusUdpPort();
        model.sonoBusTunnelPeerPort = settings.getSonoBusTunnelPeerPort();
        model.sonoBusTunnelMaxPeerPorts = settings.getSonoBusTunnelMaxPeerPorts();
        model.sonoBusExecutable = settings.getSonoBusExecutable() == null ? "" : settings.getSonoBusExecutable();
        model.invalid = false;
        model.errorMessage = null;
        return model;
    }

    /**
     * Derived flag used by the dialog to disable the WebSocket fields in direct mode.
     */
    public boolean isWebSocketMode() {
        return transport == RemoteTransportMode.WEBSOCKET;
    }

    /**
     * Derived flag used by the dialog to disable the WebSocket fields in direct mode.
     */
    public boolean isDirectMode() {
        return transport != RemoteTransportMode.WEBSOCKET;
    }

    public void updateFromDraft(String mpmHostDraft,
                                String mpmPortDraft,
                                String sessionNameDraft,
                                String passwordDraft,
                                SonoBusClientMode sonoBusModeDraft,
                                SonoBusServerMode sonoBusServerModeDraft,
                                String sonoBusUsernameDraft,
                                boolean sonoBusHeadlessDraft,
                                String sonoBusExecutableDraft) {
        updateFromDraft(mpmHostDraft, mpmPortDraft, sessionNameDraft, passwordDraft, sonoBusModeDraft,
                sonoBusServerModeDraft, sonoBusUsernameDraft, sonoBusHeadlessDraft, sonoBusExecutableDraft,
                transport, webSocketHost, Integer.toString(webSocketPort), webSocketPath, webSocketTls,
                sonoBusJitterProfile);
    }

    public void updateFromDraft(String mpmHostDraft,
                                String mpmPortDraft,
                                String sessionNameDraft,
                                String passwordDraft,
                                SonoBusClientMode sonoBusModeDraft,
                                SonoBusServerMode sonoBusServerModeDraft,
                                String sonoBusUsernameDraft,
                                boolean sonoBusHeadlessDraft,
                                String sonoBusExecutableDraft,
                                RemoteTransportMode transportDraft,
                                String webSocketHostDraft,
                                String webSocketPortDraft,
                                String webSocketPathDraft,
                                boolean webSocketTlsDraft) {
        updateFromDraft(mpmHostDraft, mpmPortDraft, sessionNameDraft, passwordDraft, sonoBusModeDraft,
                sonoBusServerModeDraft, sonoBusUsernameDraft, sonoBusHeadlessDraft, sonoBusExecutableDraft,
                transportDraft, webSocketHostDraft, webSocketPortDraft, webSocketPathDraft, webSocketTlsDraft,
                sonoBusJitterProfile);
    }

    public void updateFromDraft(String mpmHostDraft,
                                String mpmPortDraft,
                                String sessionNameDraft,
                                String passwordDraft,
                                SonoBusClientMode sonoBusModeDraft,
                                SonoBusServerMode sonoBusServerModeDraft,
                                String sonoBusUsernameDraft,
                                boolean sonoBusHeadlessDraft,
                                String sonoBusExecutableDraft,
                                RemoteTransportMode transportDraft,
                                String webSocketHostDraft,
                                String webSocketPortDraft,
                                String webSocketPathDraft,
                                boolean webSocketTlsDraft,
                                SonoBusJitterProfile sonoBusJitterProfileDraft) {
        Integer mpmPortValue = parsePort(mpmPortDraft, MAX_MPM_PORT);
        Integer webSocketPortValue = parsePort(webSocketPortDraft, 65535);
        String mpmHostValue = trimToNull(mpmHostDraft);
        String sessionNameValue = trimToNull(sessionNameDraft);
        String usernameValue = trimToNull(sonoBusUsernameDraft);
        String executableValue = trimToNull(sonoBusExecutableDraft);
        String webSocketHostValue = webSocketHostDraft == null ? "" : webSocketHostDraft.trim();
        String webSocketPathValue = trimToNull(webSocketPathDraft);
        if (webSocketPathValue == null) {
            webSocketPathValue = "/mpm";
        } else if (!webSocketPathValue.startsWith("/")) {
            webSocketPathValue = "/" + webSocketPathValue;
        }
        SonoBusClientMode clientModeValue = sonoBusModeDraft == null
                ? SonoBusClientMode.STANDALONE
                : sonoBusModeDraft;
        SonoBusServerMode modeValue = sonoBusServerModeDraft == null
                ? SonoBusServerMode.PUBLIC
                : sonoBusServerModeDraft;
        RemoteTransportMode transportValue = transportDraft == null ? RemoteTransportMode.DIRECT : transportDraft;
        String error = validationError(mpmPortValue, mpmHostValue, sessionNameValue, usernameValue,
                transportValue, webSocketPortValue);
        setInvalid(error != null);
        setErrorMessage(error);
        if (error == null) {
            setMpmHost(mpmHostValue);
            setMpmPort(mpmPortValue);
            setTransport(transportValue);
            setWebSocketHost(webSocketHostValue);
            setWebSocketPort(webSocketPortValue);
            setWebSocketPath(webSocketPathValue);
            setWebSocketTls(webSocketTlsDraft);
            setSonoBusUdpPort(sonoBusUdpPort(mpmPortValue, modeValue, transportValue));
            setSessionName(sessionNameValue);
            setPassword(passwordDraft == null ? "" : passwordDraft);
            setSonoBusMode(clientModeValue);
            setSonoBusJitterProfile(sonoBusJitterProfileDraft == null
                    ? SonoBusJitterProfile.LIVE
                    : sonoBusJitterProfileDraft);
            setVstMode(clientModeValue == SonoBusClientMode.VST);
            setStandaloneMode(clientModeValue != SonoBusClientMode.VST);
            setSonoBusServerMode(modeValue);
            setSonoBusServer(computeSonoBusServer(modeValue, mpmHostValue, transportValue));
            setSonoBusUsername(usernameValue);
            setSonoBusHeadless(sonoBusHeadlessDraft);
            setSonoBusExecutable(executableValue == null ? "" : executableValue);
        }
    }

    private int sonoBusUdpPort(int mpmPort, SonoBusServerMode mode, RemoteTransportMode transport) {
        if (transport == RemoteTransportMode.WEBSOCKET && mode == SonoBusServerMode.PRIVATE) {
            return sonoBusTunnelPeerPort + sonoBusTunnelMaxPeerPorts;
        }
        return mpmPort + 2;
    }

    private String computeSonoBusServer(SonoBusServerMode mode, String host, RemoteTransportMode transport) {
        if (mode == SonoBusServerMode.PUBLIC) {
            return SonoBusLaunchSettings.PUBLIC_SONOBUS_SERVER;
        }
        if (transport == RemoteTransportMode.WEBSOCKET) {
            return "127.0.0.1:" + ClientSettings.DEFAULT_SONOBUS_TUNNEL_LOCAL_PORT;
        }
        String trimmed = host == null ? "" : host.trim();
        return trimmed.isEmpty() ? "" : trimmed + ":" + SonoBusLaunchSettings.PRIVATE_SONOBUS_PORT;
    }

    public Optional<ClientSettings> toSettings(ClientSettings base) {
        if (invalid) {
            return Optional.empty();
        }
        ClientSettings settings = base == null ? new ClientSettings() : base.copy();
        settings.setMpmHost(mpmHost);
        settings.setMpmPort(mpmPort);
        settings.setTransport(transport);
        settings.setWebSocketHost(webSocketHost == null ? "" : webSocketHost);
        settings.setWebSocketPort(webSocketPort);
        settings.setWebSocketPath(webSocketPath == null ? "/mpm" : webSocketPath);
        settings.setWebSocketTls(webSocketTls);
        settings.setSessionName(sessionName);
        settings.setPassword(password == null ? "" : password);
        settings.setSonoBusMode(sonoBusMode);
        settings.setSonoBusJitterProfile(sonoBusJitterProfile);
        settings.setSonoBusServerMode(sonoBusServerMode);
        settings.setSonoBusUsername(sonoBusUsername);
        settings.setSonoBusHeadless(sonoBusHeadless);
        settings.setSonoBusExecutable(sonoBusExecutable == null ? "" : sonoBusExecutable);
        return Optional.of(settings);
    }

    private String validationError(Integer mpmPortValue,
                                   String mpmHostValue,
                                   String sessionNameValue,
                                   String usernameValue,
                                   RemoteTransportMode transportValue,
                                   Integer webSocketPortValue) {
        if (mpmHostValue == null) {
            return "MPM server host is required.";
        }
        if (mpmPortValue == null) {
            return "MPM server port must be a number between 1 and " + MAX_MPM_PORT + ".";
        }
        if (transportValue == RemoteTransportMode.WEBSOCKET && webSocketPortValue == null) {
            return "WebSocket port must be a number between 1 and 65535.";
        }
        if (sessionNameValue == null) {
            return "SonoBus session name is required.";
        }
        if (usernameValue == null) {
            return "SonoBus user name is required.";
        }
        return null;
    }

    private Integer parsePort(String value, int max) {
        String trimmed = trimToNull(value);
        if (trimmed == null) {
            return null;
        }
        try {
            int parsed = Integer.parseInt(trimmed);
            return parsed >= 1 && parsed <= max ? parsed : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
