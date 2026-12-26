package com.hypercube.mpm.javafx.widgets.dialog.client;

import com.hypercube.mpm.config.ClientSettings;
import com.hypercube.mpm.config.SonoBusClientMode;
import com.hypercube.mpm.config.SonoBusJitterProfile;
import com.hypercube.workshop.midiworkshop.api.ports.remote.client.transport.RemoteTransportMode;
import lombok.Getter;
import lombok.Setter;

import java.util.Optional;

/**
 * State of the client settings dialog. The SonoBus connection mode and endpoint are announced by
 * the server during session discovery and are not configured on the client side.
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
    private String sonoBusServer = "";
    private int sonoBusUdpPort = 10194;
    private String sonoBusUsername = "MPM Client";
    private boolean sonoBusHeadless = true;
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
        model.sonoBusServer = "";
        model.sonoBusUsername = settings.getSonoBusUsername() == null ? "" : settings.getSonoBusUsername();
        model.sonoBusHeadless = settings.isSonoBusHeadless();
        model.sonoBusUdpPort = settings.getMpmPort() + 2;
        model.sonoBusExecutable = settings.getSonoBusExecutable() == null ? "" : settings.getSonoBusExecutable();
        model.invalid = false;
        model.errorMessage = null;
        return model;
    }

    /**
     * Derived flag used by the dialog to disable the WebSocket fields in direct mode.
     */
    public boolean isWebMode() {
        return transport == RemoteTransportMode.WEB;
    }

    /**
     * Derived flag used by the dialog to disable the WebSocket fields in direct mode.
     */
    public boolean isDirectMode() {
        return transport != RemoteTransportMode.WEB;
    }

    public void updateFromDraft(String mpmHostDraft,
                                String mpmPortDraft,
                                String sessionNameDraft,
                                String passwordDraft,
                                SonoBusClientMode sonoBusModeDraft,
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
        RemoteTransportMode transportValue = transportDraft == null ? RemoteTransportMode.DIRECT : transportDraft;
        boolean hasWebSocketHost = !webSocketHostValue.isBlank();
        String error = validationError(mpmPortValue, mpmHostValue, hasWebSocketHost, sessionNameValue, usernameValue,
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
            setSonoBusUdpPort(mpmPortValue + 2);
            setSonoBusServer("");
            setSessionName(sessionNameValue);
            setPassword(passwordDraft == null ? "" : passwordDraft);
            setSonoBusMode(clientModeValue);
            setSonoBusJitterProfile(sonoBusJitterProfileDraft == null
                    ? SonoBusJitterProfile.LIVE
                    : sonoBusJitterProfileDraft);
            setVstMode(clientModeValue == SonoBusClientMode.VST);
            setStandaloneMode(clientModeValue != SonoBusClientMode.VST);
            setSonoBusUsername(usernameValue);
            setSonoBusHeadless(sonoBusHeadlessDraft);
            setSonoBusExecutable(executableValue == null ? "" : executableValue);
        }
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
        settings.setSonoBusUsername(sonoBusUsername);
        settings.setSonoBusHeadless(sonoBusHeadless);
        settings.setSonoBusExecutable(sonoBusExecutable == null ? "" : sonoBusExecutable);
        return Optional.of(settings);
    }

    private String validationError(Integer mpmPortValue,
                                   String mpmHostValue,
                                   boolean hasWebSocketHost,
                                   String sessionNameValue,
                                   String usernameValue,
                                   RemoteTransportMode transportValue,
                                   Integer webSocketPortValue) {
        if (transportValue == RemoteTransportMode.DIRECT) {
            if (mpmHostValue == null) {
                return "MPM server host is required.";
            }
        } else if (mpmHostValue == null && !hasWebSocketHost) {
            return "MPM server host is required.";
        }
        if (mpmPortValue == null) {
            return "MPM server port must be a number between 1 and " + MAX_MPM_PORT + ".";
        }
        if (transportValue == RemoteTransportMode.WEB && webSocketPortValue == null) {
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
