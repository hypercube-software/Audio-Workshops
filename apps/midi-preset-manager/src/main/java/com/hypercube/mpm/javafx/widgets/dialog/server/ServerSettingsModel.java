package com.hypercube.mpm.javafx.widgets.dialog.server;

import com.hypercube.mpm.config.ServerSettings;
import com.hypercube.mpm.config.SonoBusLaunchSettings;
import com.hypercube.mpm.config.SonoBusServerMode;
import lombok.Getter;
import lombok.Setter;

import java.util.Optional;

/**
 * State of the server settings dialog.
 * <p>The controls hold the draft; the model only stores the last valid values and reports
 * validation errors while the draft is invalid. The control API port and the SonoBus UDP port
 * are derived from the MPM listening port.</p>
 */
@Getter
@Setter
public class ServerSettingsModel {
    public static final int MAX_MPM_PORT = 65533;

    private boolean invalid = true;
    private String errorMessage = "MPM listening port is required.";
    private int mpmPort = 10192;
    private int apiPort = 10193;
    private String password = "";
    private String sessionName = "";
    private boolean launchSonoBus = true;
    private boolean sonoBusHeadless = false;
    private int sonoBusUdpPort = 10194;
    private String sonoBusUsername = "MPM";
    private SonoBusServerMode sonoBusServerMode = SonoBusServerMode.PUBLIC;
    private String sonoBusServer = SonoBusLaunchSettings.PUBLIC_SONOBUS_SERVER;
    private String sonoBusExecutable = "";

    public static ServerSettingsModel fromSettings(ServerSettings settings) {
        ServerSettingsModel model = new ServerSettingsModel();
        model.mpmPort = settings.getMpmPort();
        model.apiPort = settings.getApiPort();
        model.password = settings.getPassword() == null ? "" : settings.getPassword();
        model.sessionName = settings.getSessionName() == null ? "" : settings.getSessionName();
        model.launchSonoBus = settings.isLaunchSonoBus();
        model.sonoBusHeadless = settings.isSonoBusHeadless();
        model.sonoBusUdpPort = settings.getSonoBusUdpPort();
        model.sonoBusUsername = settings.getSonoBusUsername() == null ? "" : settings.getSonoBusUsername();
        model.sonoBusServerMode = settings.getSonoBusServerMode() == null
                ? SonoBusServerMode.PUBLIC
                : settings.getSonoBusServerMode();
        model.sonoBusServer = settings.getSonoBusServer();
        model.sonoBusExecutable = settings.getSonoBusExecutable() == null ? "" : settings.getSonoBusExecutable();
        model.invalid = false;
        model.errorMessage = null;
        return model;
    }

    /**
     * Validate the draft and commit it to the model only when the whole form is valid.
     */
    public void updateFromDraft(String mpmPortDraft,
                                String passwordDraft,
                                String sessionNameDraft,
                                boolean launchSonoBusDraft,
                                boolean sonoBusHeadlessDraft,
                                String sonoBusUsernameDraft,
                                String sonoBusExecutableDraft,
                                SonoBusServerMode sonoBusServerModeDraft) {
        Integer mpmPortValue = parsePort(mpmPortDraft);
        String sessionNameValue = trimToNull(sessionNameDraft);
        String usernameValue = trimToNull(sonoBusUsernameDraft);
        String executableValue = trimToNull(sonoBusExecutableDraft);
        SonoBusServerMode modeValue = sonoBusServerModeDraft == null
                ? SonoBusServerMode.PUBLIC
                : sonoBusServerModeDraft;

        String error = validationError(mpmPortValue, sessionNameValue, usernameValue, launchSonoBusDraft,
                sonoBusHeadlessDraft, modeValue);
        setInvalid(error != null);
        setErrorMessage(error);
        if (error == null) {
            setMpmPort(mpmPortValue);
            setApiPort(mpmPortValue + 1);
            setSonoBusUdpPort(mpmPortValue + 2);
            setPassword(passwordDraft == null ? "" : passwordDraft);
            setSessionName(sessionNameValue);
            setLaunchSonoBus(launchSonoBusDraft);
            setSonoBusHeadless(sonoBusHeadlessDraft);
            setSonoBusUsername(usernameValue);
            setSonoBusServerMode(modeValue);
            setSonoBusServer(modeValue == SonoBusServerMode.PUBLIC
                    ? SonoBusLaunchSettings.PUBLIC_SONOBUS_SERVER
                    : SonoBusLaunchSettings.PRIVATE_LOCAL_SONOBUS_SERVER);
            setSonoBusExecutable(executableValue == null ? "" : executableValue);
        }
    }

    public Optional<ServerSettings> toSettings(ServerSettings base) {
        if (invalid) {
            return Optional.empty();
        }
        ServerSettings settings = base == null ? new ServerSettings() : base.copy();
        settings.setMpmPort(mpmPort);
        settings.setPassword(password == null ? "" : password);
        settings.setSessionName(sessionName);
        settings.setLaunchSonoBus(launchSonoBus);
        settings.setSonoBusHeadless(sonoBusHeadless);
        settings.setSonoBusUsername(sonoBusUsername);
        settings.setSonoBusServerMode(sonoBusServerMode);
        settings.setSonoBusExecutable(sonoBusExecutable == null ? "" : sonoBusExecutable);
        return Optional.of(settings);
    }

    private String validationError(Integer mpmPortValue,
                                   String sessionNameValue,
                                   String usernameValue,
                                   boolean launchSonoBusValue,
                                   boolean headlessValue,
                                   SonoBusServerMode modeValue) {
        if (mpmPortValue == null) {
            return "MPM listening port must be a number between 1 and " + MAX_MPM_PORT + ".";
        }
        if (sessionNameValue == null) {
            return "SonoBus session name is required.";
        }
        if (usernameValue == null) {
            return "SonoBus user name is required.";
        }
        if (launchSonoBusValue && headlessValue && modeValue == SonoBusServerMode.PRIVATE) {
            return "The SonoBus embedded connection server requires SonoBus to run non-headless.";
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
