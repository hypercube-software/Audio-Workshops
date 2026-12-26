package com.hypercube.mpm.javafx.widgets.dialog.server;

import com.hypercube.mpm.config.ServerAccessMode;
import com.hypercube.mpm.config.ServerSettings;
import com.hypercube.mpm.config.SonoBusLaunchSettings;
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
    private String mpmHost = "";
    private String sonoBusPublicHost = "";
    private int mpmPort = 10192;
    private int apiPort = 10193;
    private ServerAccessMode accessMode = ServerAccessMode.DIRECT;
    private boolean sonoBusTunnel;
    private String password = "";
    private String sessionName = "";
    private boolean launchSonoBus = true;
    private boolean sonoBusHeadless = false;
    private int sonoBusUdpPort = 10194;
    private String sonoBusUsername = "MPM";
    private String sonoBusServer = SonoBusLaunchSettings.PRIVATE_LOCAL_SONOBUS_SERVER;
    private String sonoBusExecutable = "";

    public static ServerSettingsModel fromSettings(ServerSettings settings) {
        ServerSettingsModel model = new ServerSettingsModel();
        model.mpmHost = settings.getMpmHost() == null ? "" : settings.getMpmHost();
        model.sonoBusPublicHost = settings.getSonoBusPublicHost() == null ? "" : settings.getSonoBusPublicHost();
        model.mpmPort = settings.getMpmPort();
        model.apiPort = settings.getApiPort();
        model.accessMode = settings.getMode() == null ? ServerAccessMode.DIRECT : settings.getMode();
        model.sonoBusTunnel = model.accessMode == ServerAccessMode.WEB;
        model.password = settings.getPassword() == null ? "" : settings.getPassword();
        model.sessionName = settings.getSessionName() == null ? "" : settings.getSessionName();
        model.launchSonoBus = settings.isLaunchSonoBus();
        model.sonoBusHeadless = settings.isSonoBusHeadless();
        model.sonoBusUdpPort = settings.getSonoBusUdpPort();
        model.sonoBusUsername = settings.getSonoBusUsername() == null ? "" : settings.getSonoBusUsername();
        model.sonoBusServer = settings.getSonoBusServer();
        model.sonoBusExecutable = settings.getSonoBusExecutable() == null ? "" : settings.getSonoBusExecutable();
        model.invalid = false;
        model.errorMessage = null;
        return model;
    }

    /**
     * Validate the draft and commit it to the model only when the whole form is valid.
     */
    public void updateFromDraft(String mpmHostDraft,
                                String mpmPortDraft,
                                String passwordDraft,
                                String sessionNameDraft,
                                boolean launchSonoBusDraft,
                                boolean sonoBusHeadlessDraft,
                                String sonoBusUsernameDraft,
                                String sonoBusExecutableDraft,
                                String sonoBusPublicHostDraft,
                                ServerAccessMode modeDraft) {
        Integer mpmPortValue = parsePort(mpmPortDraft);
        String mpmHostValue = trimToNull(mpmHostDraft);
        String sonoBusPublicHostValue = sonoBusPublicHostDraft == null ? "" : sonoBusPublicHostDraft.trim();
        String sessionNameValue = trimToNull(sessionNameDraft);
        String usernameValue = trimToNull(sonoBusUsernameDraft);
        String executableValue = trimToNull(sonoBusExecutableDraft);
        ServerAccessMode modeValue = modeDraft == null ? ServerAccessMode.DIRECT : modeDraft;
        setSonoBusTunnel(modeValue == ServerAccessMode.WEB);

        String error = validationError(mpmPortValue, mpmHostValue, sessionNameValue, usernameValue, launchSonoBusDraft,
                sonoBusHeadlessDraft, modeValue);
        setInvalid(error != null);
        setErrorMessage(error);
        if (error == null) {
            setMpmHost(mpmHostValue == null ? "" : mpmHostValue);
            setSonoBusPublicHost(sonoBusPublicHostValue);
            setMpmPort(mpmPortValue);
            setApiPort(mpmPortValue + 1);
            setAccessMode(modeValue);
            setSonoBusUdpPort(mpmPortValue + 2);
            setPassword(passwordDraft == null ? "" : passwordDraft);
            setSessionName(sessionNameValue);
            setLaunchSonoBus(launchSonoBusDraft);
            setSonoBusHeadless(sonoBusHeadlessDraft);
            setSonoBusUsername(usernameValue);
            setSonoBusServer(sonoBusServer(modeValue, mpmHostValue, sonoBusPublicHostValue));
            setSonoBusExecutable(executableValue == null ? "" : executableValue);
        }
    }

    public Optional<ServerSettings> toSettings(ServerSettings base) {
        if (invalid) {
            return Optional.empty();
        }
        ServerSettings settings = base == null ? new ServerSettings() : base.copy();
        settings.setMpmHost(mpmHost == null ? "" : mpmHost);
        settings.setSonoBusPublicHost(sonoBusPublicHost == null ? "" : sonoBusPublicHost);
        settings.setMpmPort(mpmPort);
        settings.setMode(accessMode);
        settings.setPassword(password == null ? "" : password);
        settings.setSessionName(sessionName);
        settings.setLaunchSonoBus(launchSonoBus);
        settings.setSonoBusHeadless(sonoBusHeadless);
        settings.setSonoBusUsername(sonoBusUsername);
        settings.setSonoBusExecutable(sonoBusExecutable == null ? "" : sonoBusExecutable);
        return Optional.of(settings);
    }

    private String validationError(Integer mpmPortValue,
                                   String mpmHostValue,
                                   String sessionNameValue,
                                   String usernameValue,
                                   boolean launchSonoBusValue,
                                   boolean headlessValue,
                                   ServerAccessMode modeValue) {
        if (mpmPortValue == null) {
            return "MPM listening port must be a number between 1 and " + MAX_MPM_PORT + ".";
        }
        if (sessionNameValue == null) {
            return "SonoBus session name is required.";
        }
        if (usernameValue == null) {
            return "SonoBus user name is required.";
        }
        if (launchSonoBusValue && headlessValue) {
            return "The SonoBus embedded connection server requires SonoBus to run non-headless.";
        }
        if (launchSonoBusValue && modeValue == ServerAccessMode.DIRECT && mpmHostValue == null) {
            return "MPM server host is required in DIRECT mode.";
        }
        return null;
    }

    private String sonoBusServer(ServerAccessMode modeValue, String mpmHostValue, String sonoBusPublicHostValue) {
        if (modeValue == ServerAccessMode.WEB) {
            return SonoBusLaunchSettings.PRIVATE_LOCAL_SONOBUS_SERVER;
        }
        if (modeValue == ServerAccessMode.WEB_DIRECT) {
            String publicHost = sonoBusPublicHostValue == null ? "" : sonoBusPublicHostValue.trim();
            return (publicHost.isEmpty() ? "public IPv4 (automatic)" : publicHost)
                    + ":" + SonoBusLaunchSettings.PRIVATE_SONOBUS_PORT;
        }
        return (mpmHostValue == null || mpmHostValue.isBlank() ? "127.0.0.1" : mpmHostValue)
                + ":" + SonoBusLaunchSettings.PRIVATE_SONOBUS_PORT;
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
