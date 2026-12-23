package com.hypercube.mpm.javafx.widgets.dialog.client;

import com.hypercube.mpm.app.SonoBusService;
import com.hypercube.mpm.config.ClientSettings;
import com.hypercube.mpm.javafx.widgets.dialog.server.ServerSettingsDialogController;
import com.hypercube.util.javafx.controller.DialogController;
import com.hypercube.util.javafx.controller.DialogIcon;
import com.hypercube.util.javafx.controller.JavaFXSpringController;
import com.hypercube.util.javafx.model.ModelHelper;
import com.hypercube.util.javafx.view.properties.PropertiesHelper;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.CheckBox;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.stage.Window;
import lombok.Getter;
import lombok.Setter;

import java.io.File;
import java.util.Optional;

@JavaFXSpringController
public class ClientSettingsDialogController extends DialogController<ClientSettingsDialog, ClientSettingsModel> {
    @FXML
    TextField mpmHostField;
    @FXML
    TextField mpmPortField;
    @FXML
    TextField sonoBusServerField;
    @FXML
    TextField sessionNameField;
    @FXML
    PasswordField passwordField;
    @FXML
    TextField sonoBusUsernameField;
    @FXML
    TextField sonoBusUdpPortField;
    @FXML
    TextField sonoBusExecutableField;
    @FXML
    CheckBox sonoBusHeadlessCheck;

    @Getter
    @Setter
    private ClientSettings result;
    private ClientSettings baseSettings;

    public static Optional<ClientSettings> ask(Window owner, ClientSettings current) {
        var dlg = DialogController.buildDialog(ClientSettingsDialog.class, owner, DialogIcon.NONE, true);
        dlg.initialize(current);
        dlg.showAndWait();
        return Optional.ofNullable(dlg.getResult());
    }

    @Override
    public void onViewLoaded() {
        super.onViewLoaded();
        setModel(ModelHelper.forgeMMVM(new ClientSettingsModel()));
        PropertiesHelper.onChange(mpmHostField, this::onFormChange);
        PropertiesHelper.onChange(mpmPortField, this::onFormChange);
        PropertiesHelper.onChange(sonoBusServerField, this::onFormChange);
        PropertiesHelper.onChange(sessionNameField, this::onFormChange);
        PropertiesHelper.onChange(passwordField, this::onFormChange);
        PropertiesHelper.onChange(sonoBusUsernameField, this::onFormChange);
        PropertiesHelper.onChange(sonoBusUdpPortField, this::onFormChange);
        PropertiesHelper.onChange(sonoBusExecutableField, this::onFormChange);
        PropertiesHelper.onChange(sonoBusHeadlessCheck, (oldValue, newValue) -> onFormChange());
    }

    public void initialize(ClientSettings current) {
        baseSettings = current == null ? new ClientSettings() : current.copy();
        mpmHostField.setText(baseSettings.getMpmHost() == null ? "" : baseSettings.getMpmHost());
        mpmPortField.setText(Integer.toString(baseSettings.getMpmPort()));
        sonoBusServerField.setText(baseSettings.getSonoBusServer() == null ? "" : baseSettings.getSonoBusServer());
        sessionNameField.setText(baseSettings.getSessionName() == null ? "" : baseSettings.getSessionName());
        passwordField.setText(baseSettings.getPassword() == null ? "" : baseSettings.getPassword());
        sonoBusUsernameField.setText(baseSettings.getSonoBusUsername() == null ? "" : baseSettings.getSonoBusUsername());
        sonoBusUdpPortField.setText(Integer.toString(baseSettings.getSonoBusUdpPort()));
        sonoBusExecutableField.setText(SonoBusService.resolveExecutable(baseSettings)
                .map(File::getAbsolutePath)
                .orElse(""));
        sonoBusHeadlessCheck.setSelected(baseSettings.isSonoBusHeadless());
        onFormChange();
    }

    private void onFormChange() {
        getModel().updateFromDraft(
                mpmHostField.getText(),
                mpmPortField.getText(),
                sessionNameField.getText(),
                passwordField.getText(),
                sonoBusServerField.getText(),
                sonoBusUsernameField.getText(),
                sonoBusHeadlessCheck.isSelected(),
                sonoBusUdpPortField.getText(),
                sonoBusExecutableField.getText());
    }

    @FXML
    public void onLocateSonoBus(ActionEvent event) {
        File selected = ServerSettingsDialogController.chooseSonoBusExecutable(getDialogStage(),
                sonoBusExecutableField.getText());
        if (selected != null) {
            sonoBusExecutableField.setText(selected.getAbsolutePath());
            onFormChange();
        }
    }

    @FXML
    public void onOk(ActionEvent event) {
        getModel().toSettings(baseSettings)
                .ifPresent(settings -> {
                    result = settings;
                    close();
                });
    }

    @FXML
    public void onCancel(ActionEvent event) {
        result = null;
        close();
    }
}
