package com.hypercube.mpm.javafx.widgets.dialog.client;

import com.hypercube.mpm.config.ClientSettings;
import com.hypercube.mpm.config.SonoBusLaunchSettings;
import com.hypercube.mpm.config.SonoBusServerMode;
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
    private String sessionName = "";
    private String password = "";
    private String sonoBusServer = SonoBusLaunchSettings.PUBLIC_SONOBUS_SERVER;
    private SonoBusServerMode sonoBusServerMode = SonoBusServerMode.PUBLIC;
    private String sonoBusUsername = "MPM Client";
    private boolean sonoBusHeadless = true;
    private int sonoBusUdpPort = 10194;
    private String sonoBusExecutable = "";

    public static ClientSettingsModel fromSettings(ClientSettings settings) {
        ClientSettingsModel model = new ClientSettingsModel();
        model.mpmHost = settings.getMpmHost() == null ? "" : settings.getMpmHost();
        model.mpmPort = settings.getMpmPort();
        model.sessionName = settings.getSessionName() == null ? "" : settings.getSessionName();
        model.password = settings.getPassword() == null ? "" : settings.getPassword();
        model.sonoBusServerMode = settings.getSonoBusServerMode() == null
                ? SonoBusServerMode.PUBLIC
                : settings.getSonoBusServerMode();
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
                                SonoBusServerMode sonoBusServerModeDraft,
                                String sonoBusUsernameDraft,
                                boolean sonoBusHeadlessDraft,
                                String sonoBusExecutableDraft) {
        Integer mpmPortValue = parsePort(mpmPortDraft);
        String mpmHostValue = trimToNull(mpmHostDraft);
        String sessionNameValue = trimToNull(sessionNameDraft);
        String usernameValue = trimToNull(sonoBusUsernameDraft);
        String executableValue = trimToNull(sonoBusExecutableDraft);
        SonoBusServerMode modeValue = sonoBusServerModeDraft == null
                ? SonoBusServerMode.PUBLIC
                : sonoBusServerModeDraft;
        String error = validationError(mpmPortValue, mpmHostValue, sessionNameValue, usernameValue);
        setInvalid(error != null);
        setErrorMessage(error);
        if (error == null) {
            setMpmHost(mpmHostValue);
            setMpmPort(mpmPortValue);
            setSonoBusUdpPort(mpmPortValue + 2);
            setSessionName(sessionNameValue);
            setPassword(passwordDraft == null ? "" : passwordDraft);
            setSonoBusServerMode(modeValue);
            setSonoBusServer(computeSonoBusServer(modeValue, mpmHostValue));
            setSonoBusUsername(usernameValue);
            setSonoBusHeadless(sonoBusHeadlessDraft);
            setSonoBusExecutable(executableValue == null ? "" : executableValue);
        }
    }

    private String computeSonoBusServer(SonoBusServerMode mode, String host) {
        if (mode == SonoBusServerMode.PUBLIC) {
            return SonoBusLaunchSettings.PUBLIC_SONOBUS_SERVER;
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
        settings.setSessionName(sessionName);
        settings.setPassword(password == null ? "" : password);
        settings.setSonoBusServerMode(sonoBusServerMode);
        settings.setSonoBusUsername(sonoBusUsername);
        settings.setSonoBusHeadless(sonoBusHeadless);
        settings.setSonoBusExecutable(sonoBusExecutable == null ? "" : sonoBusExecutable);
        return Optional.of(settings);
    }

    private String validationError(Integer mpmPortValue,
                                   String mpmHostValue,
                                   String sessionNameValue,
                                   String usernameValue) {
        if (mpmHostValue == null) {
            return "MPM server host is required.";
        }
        if (mpmPortValue == null) {
            return "MPM server port must be a number between 1 and " + MAX_MPM_PORT + ".";
        }
        if (sessionNameValue == null) {
            return "SonoBus session name is required.";
        }
        if (usernameValue == null) {
            return "SonoBus user name is required.";
        }
        return null;
    }

    private Integer parsePort(String value) {
        String trimmed = trimToNull(value);
        if (trimmed == null) {
            return null;
        }
        try {
            int parsed = Integer.parseInt(trimmed);
            return parsed >= 1 && parsed <= MAX_MPM_PORT ? parsed : null;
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
