package com.hypercube.mpm.javafx.widgets.dialog.server;

import com.hypercube.mpm.app.SonoBusService;
import com.hypercube.mpm.config.ServerSettings;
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
import javafx.stage.FileChooser;
import javafx.stage.Window;
import lombok.Getter;
import lombok.Setter;

import java.io.File;
import java.util.Optional;

@JavaFXSpringController
public class ServerSettingsDialogController extends DialogController<ServerSettingsDialog, ServerSettingsModel> {
    @FXML
    TextField mpmPortField;
    @FXML
    TextField apiPortField;
    @FXML
    PasswordField passwordField;
    @FXML
    TextField sessionNameField;
    @FXML
    TextField sonoBusUdpPortField;
    @FXML
    TextField sonoBusUsernameField;
    @FXML
    TextField sonoBusServerField;
    @FXML
    TextField sonoBusExecutableField;
    @FXML
    CheckBox launchSonoBusCheck;
    @FXML
    CheckBox sonoBusHeadlessCheck;

    @Getter
    @Setter
    private ServerSettings result;
    private ServerSettings baseSettings;

    /**
     * Ask for the remote access server settings.
     *
     * @param current     current settings used as defaults
     * @param actionLabel label of the primary action button (for instance "Start server")
     * @return the edited settings, or an empty optional when the dialog is cancelled
     */
    public static Optional<ServerSettings> ask(Window owner, ServerSettings current, String actionLabel) {
        var dlg = DialogController.buildDialog(ServerSettingsDialog.class, owner, DialogIcon.NONE, true);
        dlg.initialize(current, actionLabel);
        dlg.showAndWait();
        return Optional.ofNullable(dlg.getResult());
    }

    @Override
    public void onViewLoaded() {
        super.onViewLoaded();
        setModel(ModelHelper.forgeMMVM(new ServerSettingsModel()));
        PropertiesHelper.onChange(mpmPortField, this::onFormChange);
        PropertiesHelper.onChange(apiPortField, this::onFormChange);
        PropertiesHelper.onChange(passwordField, this::onFormChange);
        PropertiesHelper.onChange(sessionNameField, this::onFormChange);
        PropertiesHelper.onChange(sonoBusUdpPortField, this::onFormChange);
        PropertiesHelper.onChange(sonoBusUsernameField, this::onFormChange);
        PropertiesHelper.onChange(sonoBusServerField, this::onFormChange);
        PropertiesHelper.onChange(sonoBusExecutableField, this::onFormChange);
        PropertiesHelper.onChange(launchSonoBusCheck, (oldValue, newValue) -> onFormChange());
        PropertiesHelper.onChange(sonoBusHeadlessCheck, (oldValue, newValue) -> onFormChange());
    }

    public void initialize(ServerSettings current, String actionLabel) {
        baseSettings = current == null ? new ServerSettings() : current.copy();
        if (actionLabel != null && !actionLabel.isBlank()) {
            getView().setActionLabel(actionLabel);
        }
        mpmPortField.setText(Integer.toString(baseSettings.getMpmPort()));
        apiPortField.setText(Integer.toString(baseSettings.getApiPort()));
        passwordField.setText(baseSettings.getPassword() == null ? "" : baseSettings.getPassword());
        sessionNameField.setText(baseSettings.getSessionName() == null ? "" : baseSettings.getSessionName());
        sonoBusUdpPortField.setText(Integer.toString(baseSettings.getSonoBusUdpPort()));
        sonoBusUsernameField.setText(baseSettings.getSonoBusUsername() == null ? "" : baseSettings.getSonoBusUsername());
        sonoBusServerField.setText(baseSettings.getSonoBusServer() == null ? "" : baseSettings.getSonoBusServer());
        sonoBusExecutableField.setText(SonoBusService.resolveExecutable(baseSettings)
                .map(File::getAbsolutePath)
                .orElse(""));
        launchSonoBusCheck.setSelected(baseSettings.isLaunchSonoBus());
        sonoBusHeadlessCheck.setSelected(baseSettings.isSonoBusHeadless());
        onFormChange();
    }

    private void onFormChange() {
        getModel().updateFromDraft(
                mpmPortField.getText(),
                apiPortField.getText(),
                passwordField.getText(),
                sessionNameField.getText(),
                launchSonoBusCheck.isSelected(),
                sonoBusHeadlessCheck.isSelected(),
                sonoBusUdpPortField.getText(),
                sonoBusUsernameField.getText(),
                sonoBusServerField.getText(),
                sonoBusExecutableField.getText());
    }

    @FXML
    public void onLocateSonoBus(ActionEvent event) {
        File selected = chooseSonoBusExecutable(getDialogStage(), sonoBusExecutableField.getText());
        if (selected != null) {
            sonoBusExecutableField.setText(selected.getAbsolutePath());
            onFormChange();
        }
    }

    public static File chooseSonoBusExecutable(Window owner, String currentExecutable) {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Locate SonoBus executable");
        chooser.getExtensionFilters()
                .addAll(
                        new FileChooser.ExtensionFilter("SonoBus executable", "SonoBus.exe", "sonobus", "SonoBus"),
                        new FileChooser.ExtensionFilter("All files", "*.*")
                );
        File initialDirectory = initialDirectory(currentExecutable);
        if (initialDirectory != null) {
            chooser.setInitialDirectory(initialDirectory);
        }
        return chooser.showOpenDialog(owner);
    }

    /**
     * Folder where the file chooser must open: the folder containing the current executable
     * path, or the directory itself when the field holds a folder. Returns {@code null} when
     * nothing is known, so the system file chooser opens at its default location.
     */
    public static File initialDirectory(String currentExecutable) {
        if (currentExecutable == null || currentExecutable.isBlank()) {
            return null;
        }
        File file = new File(currentExecutable.trim());
        File directory = file.isDirectory() ? file : file.getParentFile();
        return directory != null && directory.isDirectory() ? directory : null;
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
