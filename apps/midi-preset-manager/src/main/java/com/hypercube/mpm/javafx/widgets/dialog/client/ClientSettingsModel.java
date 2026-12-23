package com.hypercube.mpm.javafx.widgets.dialog.client;

import com.hypercube.mpm.config.ClientSettings;
import lombok.Getter;
import lombok.Setter;

import java.util.Optional;

/**
 * State of the client settings dialog.
 */
@Getter
@Setter
public class ClientSettingsModel {
    private boolean invalid = true;
    private String errorMessage = "MPM server host is required.";
    private String mpmHost = "";
    private int mpmPort = 10192;
    private String sessionName = "";
    private String password = "";
    private String sonoBusServer = "";
    private String sonoBusUsername = "MPM Client";
    private boolean sonoBusHeadless = true;
    private int sonoBusUdpPort = 55207;
    private String sonoBusExecutable = "";

    public static ClientSettingsModel fromSettings(ClientSettings settings) {
        ClientSettingsModel model = new ClientSettingsModel();
        model.mpmHost = settings.getMpmHost() == null ? "" : settings.getMpmHost();
        model.mpmPort = settings.getMpmPort();
        model.sessionName = settings.getSessionName() == null ? "" : settings.getSessionName();
        model.password = settings.getPassword() == null ? "" : settings.getPassword();
        model.sonoBusServer = settings.getSonoBusServer() == null ? "" : settings.getSonoBusServer();
        model.sonoBusUsername = settings.getSonoBusUsername() == null ? "" : settings.getSonoBusUsername();
        model.sonoBusHeadless = settings.isSonoBusHeadless();
        model.sonoBusUdpPort = settings.getSonoBusUdpPort();
        model.sonoBusExecutable = settings.getSonoBusExecutable() == null ? "" : settings.getSonoBusExecutable();
        model.invalid = false;
        model.errorMessage = null;
        return model;
    }

    public void updateFromDraft(String mpmHostDraft,
                                String mpmPortDraft,
                                String sessionNameDraft,
                                String passwordDraft,
                                String sonoBusServerDraft,
                                String sonoBusUsernameDraft,
                                boolean sonoBusHeadlessDraft,
                                String sonoBusUdpPortDraft,
                                String sonoBusExecutableDraft) {
        Integer mpmPortValue = parsePort(mpmPortDraft);
        Integer udpPortValue = parsePort(sonoBusUdpPortDraft);
        String mpmHostValue = trimToNull(mpmHostDraft);
        String sessionNameValue = trimToNull(sessionNameDraft);
        // Empty is allowed: MPM derives <mpmHost>:10999.
        String serverValue = trimToNull(sonoBusServerDraft);
        String usernameValue = trimToNull(sonoBusUsernameDraft);
        String executableValue = trimToNull(sonoBusExecutableDraft);
        String error = validationError(mpmPortValue, udpPortValue, mpmHostValue, sessionNameValue, serverValue, usernameValue);
        setInvalid(error != null);
        setErrorMessage(error);
        if (error == null) {
            setMpmHost(mpmHostValue);
            setMpmPort(mpmPortValue);
            setSessionName(sessionNameValue);
            setPassword(passwordDraft == null ? "" : passwordDraft);
            setSonoBusServer(serverValue == null ? "" : serverValue);
            setSonoBusUsername(usernameValue);
            setSonoBusHeadless(sonoBusHeadlessDraft);
            setSonoBusUdpPort(udpPortValue);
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
        settings.setSessionName(sessionName);
        settings.setPassword(password == null ? "" : password);
        settings.setSonoBusServer(sonoBusServer == null ? "" : sonoBusServer);
        settings.setSonoBusUsername(sonoBusUsername);
        settings.setSonoBusHeadless(sonoBusHeadless);
        settings.setSonoBusUdpPort(sonoBusUdpPort);
        settings.setSonoBusExecutable(sonoBusExecutable == null ? "" : sonoBusExecutable);
        return Optional.of(settings);
    }

    private String validationError(Integer mpmPortValue,
                                   Integer udpPortValue,
                                   String mpmHostValue,
                                   String sessionNameValue,
                                   String serverValue,
                                   String usernameValue) {
        if (mpmHostValue == null) {
            return "MPM server host is required.";
        }
        if (mpmPortValue == null) {
            return "MPM server port must be a number between 1 and 65535.";
        }
        if (udpPortValue == null) {
            return "SonoBus UDP port must be a number between 1 and 65535.";
        }
        if (sessionNameValue == null) {
            return "SonoBus session name is required.";
        }
        if (serverValue != null && !validServer(serverValue)) {
            return "SonoBus connection server must be host or host:port.";
        }
        if (usernameValue == null) {
            return "SonoBus user name is required.";
        }
        return null;
    }

    private boolean validServer(String value) {
        int separator = value.lastIndexOf(':');
        if (separator < 0) {
            return !value.isBlank();
        }
        String host = value.substring(0, separator);
        String port = value.substring(separator + 1);
        if (host.isBlank()) {
            return false;
        }
        return parsePort(port) != null;
    }

    private Integer parsePort(String value) {
        String trimmed = trimToNull(value);
        if (trimmed == null) {
            return null;
        }
        try {
            int parsed = Integer.parseInt(trimmed);
            return parsed >= 1 && parsed <= 65535 ? parsed : null;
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
