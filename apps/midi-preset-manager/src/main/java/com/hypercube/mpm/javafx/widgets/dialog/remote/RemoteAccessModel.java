package com.hypercube.mpm.javafx.widgets.dialog.remote;

import lombok.Getter;
import lombok.Setter;

import java.util.Optional;

/**
 * State of the remote access dialog.
 * <p>The model only stores the last <b>valid</b> host/port/password. The controls hold the draft:
 * while the draft is invalid, the committed values are left untouched and the dialog reports the
 * error through {@link #isInvalid()} and {@link #getErrorMessage()}.</p>
 */
@Getter
@Setter
public class RemoteAccessModel {
    private String host;
    private int port;
    private String password;
    private boolean invalid = true;
    private String errorMessage = "Host is required.";

    /**
     * Validate the current text of the dialog and commit it to the model when the whole form is valid.
     *
     * @param hostDraft     current text of the host field
     * @param portDraft     current text of the port field
     * @param passwordDraft current text of the password field
     */
    public void updateFromDraft(String hostDraft, String portDraft, String passwordDraft) {
        String validHost = trimToNull(hostDraft);
        Integer validPort = parsePort(portDraft);
        String error = validationError(validHost, validPort);
        setInvalid(error != null);
        setErrorMessage(error);
        if (error == null) {
            setHost(validHost);
            setPort(validPort);
            setPassword(trimToNull(passwordDraft));
        }
    }

    /**
     * @return the committed credentials, or an empty optional when the form is invalid
     */
    public Optional<RemoteAccess> toRemoteAccess() {
        if (invalid) {
            return Optional.empty();
        }
        return Optional.of(new RemoteAccess(host, port, password));
    }

    private String validationError(String host, Integer port) {
        if (host == null) {
            return "Host is required.";
        }
        if (port == null) {
            return "Port must be a number between 1 and 65535.";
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
