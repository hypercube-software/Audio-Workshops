package com.hypercube.mpm.javafx.widgets.dialog.remote;

import com.hypercube.util.javafx.controller.DialogController;
import com.hypercube.util.javafx.controller.DialogIcon;
import com.hypercube.util.javafx.controller.JavaFXSpringController;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.stage.Window;
import lombok.Getter;
import lombok.Setter;

import java.util.Optional;

@JavaFXSpringController
public class RemoteAccessDialogController extends DialogController<RemoteAccessDialog, Void> {
    @FXML
    TextField hostField;
    @FXML
    TextField portField;
    @FXML
    PasswordField passwordField;
    @FXML
    Label errorLabel;

    @Getter
    @Setter
    private RemoteAccess result;

    /**
     * Ask for the credentials of a remote MIDI server.
     *
     * @param host     initial host, can be null
     * @param port     initial port, can be null
     * @param password initial password, can be null
     * @return the entered credentials, or an empty optional when the dialog is cancelled
     */
    public static Optional<RemoteAccess> ask(Window owner, String host, String port, String password) {
        var dlg = DialogController.buildDialog(RemoteAccessDialog.class, owner, DialogIcon.NONE, true);
        dlg.getView()
                .setHost(host);
        dlg.getView()
                .setPort(port);
        dlg.getView()
                .setPassword(password);
        dlg.showAndWait();
        return Optional.ofNullable(dlg.getResult());
    }

    @Override
    public void onViewLoaded() {
        super.onViewLoaded();
        hostField.textProperty()
                .bindBidirectional(getView().hostProperty());
        portField.textProperty()
                .bindBidirectional(getView().portProperty());
        passwordField.textProperty()
                .bindBidirectional(getView().passwordProperty());
        hideError();
    }

    @FXML
    public void onOk(ActionEvent event) {
        String host = trimToNull(getView().getHost());
        String port = trimToNull(getView().getPort());
        if (host == null) {
            showError("Host is required.");
            return;
        }
        int portNumber;
        try {
            portNumber = Integer.parseInt(port);
        } catch (NumberFormatException | NullPointerException e) {
            showError("Port must be a number between 1 and 65535.");
            return;
        }
        if (portNumber < 1 || portNumber > 65535) {
            showError("Port must be a number between 1 and 65535.");
            return;
        }
        String password = trimToNull(getView().getPassword());
        result = new RemoteAccess(host, portNumber, password);
        close();
    }

    @FXML
    public void onCancel(ActionEvent event) {
        result = null;
        close();
    }

    private void showError(String message) {
        errorLabel.setText(message);
        errorLabel.setVisible(true);
        errorLabel.setManaged(true);
    }

    private void hideError() {
        errorLabel.setText(null);
        errorLabel.setVisible(false);
        errorLabel.setManaged(false);
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
