package com.hypercube.mpm.javafx.widgets.dialog.client;

import com.hypercube.mpm.app.SonoBusService;
import com.hypercube.mpm.config.ClientSettings;
import com.hypercube.mpm.config.SonoBusLaunchSettings;
import com.hypercube.mpm.config.SonoBusServerMode;
import com.hypercube.mpm.javafx.widgets.dialog.HeadlessModeConverter;
import com.hypercube.mpm.javafx.widgets.dialog.SonoBusServerModeConverter;
import com.hypercube.mpm.javafx.widgets.dialog.server.ServerSettingsDialogController;
import com.hypercube.util.javafx.controller.DialogController;
import com.hypercube.util.javafx.controller.DialogIcon;
import com.hypercube.util.javafx.controller.JavaFXSpringController;
import com.hypercube.util.javafx.model.ModelHelper;
import com.hypercube.util.javafx.view.properties.PropertiesHelper;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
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
    ComboBox<SonoBusServerMode> serverModeCombo;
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
    ComboBox<Boolean> headlessCombo;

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
        serverModeCombo.getItems()
                .setAll(SonoBusServerMode.values());
        serverModeCombo.setConverter(SonoBusServerModeConverter.INSTANCE);
        headlessCombo.getItems()
                .setAll(Boolean.FALSE, Boolean.TRUE);
        headlessCombo.setConverter(HeadlessModeConverter.INSTANCE);
        PropertiesHelper.onChange(mpmHostField, this::onFormChange);
        PropertiesHelper.onChange(mpmPortField, this::onFormChange);
        PropertiesHelper.onChange(serverModeCombo, (oldValue, newValue) -> onFormChange());
        PropertiesHelper.onChange(sessionNameField, this::onFormChange);
        PropertiesHelper.onChange(passwordField, this::onFormChange);
        PropertiesHelper.onChange(sonoBusUsernameField, this::onFormChange);
        PropertiesHelper.onChange(sonoBusExecutableField, this::onFormChange);
        PropertiesHelper.onChange(headlessCombo, (oldValue, newValue) -> onFormChange());
    }

    public void initialize(ClientSettings current) {
        baseSettings = current == null ? new ClientSettings() : current.copy();
        mpmHostField.setText(baseSettings.getMpmHost() == null ? "" : baseSettings.getMpmHost());
        mpmPortField.setText(Integer.toString(baseSettings.getMpmPort()));
        sessionNameField.setText(baseSettings.getSessionName() == null ? "" : baseSettings.getSessionName());
        passwordField.setText(baseSettings.getPassword() == null ? "" : baseSettings.getPassword());
        sonoBusUsernameField.setText(baseSettings.getSonoBusUsername() == null ? "" : baseSettings.getSonoBusUsername());
        sonoBusExecutableField.setText(SonoBusService.resolveExecutable(baseSettings)
                .map(File::getAbsolutePath)
                .orElse(""));
        headlessCombo.setValue(baseSettings.isSonoBusHeadless());
        serverModeCombo.setValue(baseSettings.getSonoBusServerMode() == null
                ? SonoBusServerMode.PUBLIC
                : baseSettings.getSonoBusServerMode());
        onFormChange();
    }

    private void onFormChange() {
        getModel().updateFromDraft(
                mpmHostField.getText(),
                mpmPortField.getText(),
                sessionNameField.getText(),
                passwordField.getText(),
                currentServerMode(),
                sonoBusUsernameField.getText(),
                Boolean.TRUE.equals(headlessCombo.getValue()),
                sonoBusExecutableField.getText());
        updateComputedFields();
    }

    private SonoBusServerMode currentServerMode() {
        SonoBusServerMode mode = serverModeCombo.getValue();
        return mode == null ? SonoBusServerMode.PUBLIC : mode;
    }

    private void updateComputedFields() {
        Integer port = parsePort(mpmPortField.getText());
        if (port != null) {
            sonoBusUdpPortField.setText(Integer.toString(port + 2));
        } else {
            sonoBusUdpPortField.setText("");
        }
        if (currentServerMode() == SonoBusServerMode.PUBLIC) {
            sonoBusServerField.setText(SonoBusLaunchSettings.PUBLIC_SONOBUS_SERVER);
        } else {
            String host = mpmHostField.getText() == null ? "" : mpmHostField.getText().trim();
            sonoBusServerField.setText(host.isEmpty()
                    ? ""
                    : host + ":" + SonoBusLaunchSettings.PRIVATE_SONOBUS_PORT);
        }
    }

    private Integer parsePort(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            int port = Integer.parseInt(value.trim());
            return port >= 1 && port <= ClientSettingsModel.MAX_MPM_PORT ? port : null;
        } catch (NumberFormatException e) {
            return null;
        }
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
