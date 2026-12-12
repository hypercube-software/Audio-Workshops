package com.hypercube.mpm.javafx.widgets.dialog.remote;

import com.hypercube.util.javafx.controller.DialogController;
import com.hypercube.util.javafx.controller.DialogIcon;
import com.hypercube.util.javafx.controller.JavaFXSpringController;
import com.hypercube.util.javafx.model.ModelHelper;
import com.hypercube.util.javafx.view.properties.PropertiesHelper;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.stage.Window;
import lombok.Getter;
import lombok.Setter;

import java.util.Optional;

@JavaFXSpringController
public class RemoteAccessDialogController extends DialogController<RemoteAccessDialog, RemoteAccessModel> {
    @FXML
    TextField hostField;
    @FXML
    TextField portField;
    @FXML
    PasswordField passwordField;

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
        dlg.initialize(host, port, password);
        dlg.showAndWait();
        return Optional.ofNullable(dlg.getResult());
    }

    @Override
    public void onViewLoaded() {
        super.onViewLoaded();
        setModel(ModelHelper.forgeMMVM(new RemoteAccessModel()));
        PropertiesHelper.onChange(hostField, this::onFormChange);
        PropertiesHelper.onChange(portField, this::onFormChange);
        PropertiesHelper.onChange(passwordField, this::onFormChange);
    }

    /**
     * Fill the dialog from an existing configuration.
     * <p>The listeners installed in {@link #onViewLoaded()} validate the draft and commit it to the
     * model when the whole form is valid.</p>
     */
    public void initialize(String host, String port, String password) {
        hostField.setText(host == null ? "" : host);
        portField.setText(port == null ? "" : port);
        passwordField.setText(password == null ? "" : password);
        onFormChange();
    }

    private void onFormChange() {
        getModel().updateFromDraft(hostField.getText(), portField.getText(), passwordField.getText());
    }

    @FXML
    public void onOk(ActionEvent event) {
        getModel().toRemoteAccess()
                .ifPresent(access -> {
                    result = access;
                    close();
                });
    }

    @FXML
    public void onCancel(ActionEvent event) {
        result = null;
        close();
    }
}
