package com.hypercube.mpm.javafx.widgets.dialog.server;

import com.hypercube.mpm.config.ServerSettings;
import lombok.Getter;
import lombok.Setter;

import java.util.Locale;
import java.util.Optional;

/**
 * State of the server settings dialog.
 * <p>The controls hold the draft; the model only stores the last valid values and reports
 * validation errors while the draft is invalid.</p>
 */
@Getter
@Setter
public class ServerSettingsModel {
    private boolean invalid = true;
    private String errorMessage = "MPM listening port is required.";
    private int mpmPort = 10192;
    private int apiPort = 10193;
    private String password = "";
    private String sessionName = "";
    private boolean launchSonoBus = true;
    private boolean sonoBusHeadless = false;
    private int sonoBusUdpPort = 55207;
    private String sonoBusUsername = "MPM";
    private String sonoBusServer = "127.0.0.1:10999";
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
        model.sonoBusServer = settings.getSonoBusServer() == null ? "" : settings.getSonoBusServer();
        model.sonoBusExecutable = settings.getSonoBusExecutable() == null ? "" : settings.getSonoBusExecutable();
        model.invalid = false;
        model.errorMessage = null;
        return model;
    }

    /**
     * Validate the draft and commit it to the model only when the whole form is valid.
     */
    public void updateFromDraft(String mpmPortDraft,
                                String apiPortDraft,
                                String passwordDraft,
                                String sessionNameDraft,
                                boolean launchSonoBusDraft,
                                boolean sonoBusHeadlessDraft,
                                String sonoBusUdpPortDraft,
                                String sonoBusUsernameDraft,
                                String sonoBusServerDraft,
                                String sonoBusExecutableDraft) {
        Integer mpmPortValue = parsePort(mpmPortDraft);
        Integer apiPortValue = parsePort(apiPortDraft);
        Integer udpPortValue = parsePort(sonoBusUdpPortDraft);
        String sessionNameValue = trimToNull(sessionNameDraft);
        String usernameValue = trimToNull(sonoBusUsernameDraft);
        String serverValue = trimToNull(sonoBusServerDraft);
        String executableValue = trimToNull(sonoBusExecutableDraft);

        String error = validationError(mpmPortValue, apiPortValue, udpPortValue, sessionNameValue, usernameValue,
                serverValue, launchSonoBusDraft, sonoBusHeadlessDraft);
        setInvalid(error != null);
        setErrorMessage(error);
        if (error == null) {
            setMpmPort(mpmPortValue);
            setApiPort(apiPortValue);
            setPassword(passwordDraft == null ? "" : passwordDraft);
            setSessionName(sessionNameValue);
            setLaunchSonoBus(launchSonoBusDraft);
            setSonoBusHeadless(sonoBusHeadlessDraft);
            setSonoBusUdpPort(udpPortValue);
            setSonoBusUsername(usernameValue);
            setSonoBusServer(serverValue);
            setSonoBusExecutable(executableValue == null ? "" : executableValue);
        }
    }

    public Optional<ServerSettings> toSettings(ServerSettings base) {
        if (invalid) {
            return Optional.empty();
        }
        ServerSettings settings = base == null ? new ServerSettings() : base.copy();
        settings.setMpmPort(mpmPort);
        settings.setApiPort(apiPort);
        settings.setPassword(password == null ? "" : password);
        settings.setSessionName(sessionName);
        settings.setLaunchSonoBus(launchSonoBus);
        settings.setSonoBusHeadless(sonoBusHeadless);
        settings.setSonoBusUdpPort(sonoBusUdpPort);
        settings.setSonoBusUsername(sonoBusUsername);
        settings.setSonoBusServer(sonoBusServer);
        settings.setSonoBusExecutable(sonoBusExecutable == null ? "" : sonoBusExecutable);
        return Optional.of(settings);
    }

    private String validationError(Integer mpmPortValue,
                                   Integer apiPortValue,
                                   Integer udpPortValue,
                                   String sessionNameValue,
                                   String usernameValue,
                                   String serverValue,
                                   boolean launchSonoBusValue,
                                   boolean headlessValue) {
        if (mpmPortValue == null) {
            return "MPM listening port must be a number between 1 and 65535.";
        }
        if (apiPortValue == null) {
            return "Control API port must be a number between 1 and 65535.";
        }
        if (udpPortValue == null) {
            return "SonoBus UDP port must be a number between 1 and 65535.";
        }
        if (mpmPortValue.equals(apiPortValue)) {
            return "The MPM port and the control API port must be different.";
        }
        if (mpmPortValue.equals(udpPortValue)) {
            return "The MPM port and the SonoBus UDP port must be different.";
        }
        if (sessionNameValue == null) {
            return "SonoBus session name is required.";
        }
        if (usernameValue == null) {
            return "SonoBus user name is required.";
        }
        if (serverValue == null) {
            return "SonoBus connection server is required.";
        }
        if (!validServer(serverValue)) {
            return "SonoBus connection server must be host or host:port.";
        }
        if (launchSonoBusValue && headlessValue && isLocalServer(serverValue)) {
            return "The SonoBus embedded connection server requires SonoBus to run non-headless.";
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

    private boolean isLocalServer(String value) {
        String host = value;
        int separator = value.lastIndexOf(':');
        if (separator > 0) {
            host = value.substring(0, separator);
        }
        String normalized = host.trim()
                .toLowerCase(Locale.ROOT);
        return normalized.equals("localhost")
                || normalized.equals("127.0.0.1")
                || normalized.equals("::1")
                || normalized.equals("[::1]");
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
