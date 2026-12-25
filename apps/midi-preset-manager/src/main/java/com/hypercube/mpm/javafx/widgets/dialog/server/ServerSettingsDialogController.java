package com.hypercube.mpm.javafx.widgets.dialog.server;

import com.hypercube.mpm.app.SonoBusService;
import com.hypercube.mpm.config.ServerSettings;
import com.hypercube.mpm.config.SonoBusLaunchSettings;
import com.hypercube.mpm.config.SonoBusServerMode;
import com.hypercube.mpm.javafx.widgets.dialog.HeadlessModeConverter;
import com.hypercube.mpm.javafx.widgets.dialog.SonoBusServerModeConverter;
import com.hypercube.workshop.midiworkshop.api.ports.remote.client.transport.RemoteTransportMode;
import com.hypercube.util.javafx.controller.DialogController;
import com.hypercube.util.javafx.controller.DialogIcon;
import com.hypercube.util.javafx.controller.JavaFXSpringController;
import com.hypercube.util.javafx.model.ModelHelper;
import com.hypercube.util.javafx.view.properties.PropertiesHelper;
import javafx.collections.FXCollections;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.stage.FileChooser;
import javafx.stage.Window;
import javafx.util.StringConverter;
import lombok.Getter;
import lombok.Setter;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@JavaFXSpringController
public class ServerSettingsDialogController extends DialogController<ServerSettingsDialog, ServerSettingsModel> {
    private static final StringConverter<RemoteTransportMode> TRANSPORT_CONVERTER = new StringConverter<>() {
        @Override
        public String toString(RemoteTransportMode mode) {
            if (mode == null) {
                return "";
            }
            return switch (mode) {
                case DIRECT -> "Direct (TCP+UDP, lowest latency)";
                case WEBSOCKET -> "MPM over HTTP (WebSocket, no UDP)";
            };
        }

        @Override
        public RemoteTransportMode fromString(String value) {
            return RemoteTransportMode.WEBSOCKET.name()
                    .equals(value) ? RemoteTransportMode.WEBSOCKET : RemoteTransportMode.DIRECT;
        }
    };

    @FXML
    ComboBox<String> mpmHostField;
    @FXML
    ComboBox<RemoteTransportMode> transportCombo;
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
    ComboBox<SonoBusServerMode> serverModeCombo;
    @FXML
    TextField sonoBusServerField;
    @FXML
    ComboBox<String> sonoBusPublicHostField;
    @FXML
    TextField sonoBusExecutableField;
    @FXML
    CheckBox launchSonoBusCheck;
    @FXML
    ComboBox<Boolean> headlessCombo;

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
        return ask(owner, current, actionLabel, List.of());
    }

    public static Optional<ServerSettings> ask(Window owner, ServerSettings current, String actionLabel,
                                               List<String> hostHistory) {
        var dlg = DialogController.buildDialog(ServerSettingsDialog.class, owner, DialogIcon.NONE, true);
        dlg.initialize(current, actionLabel, hostHistory);
        dlg.showAndWait();
        return Optional.ofNullable(dlg.getResult());
    }

    @Override
    public void onViewLoaded() {
        super.onViewLoaded();
        setModel(ModelHelper.forgeMMVM(new ServerSettingsModel()));
        transportCombo.getItems()
                .setAll(RemoteTransportMode.values());
        transportCombo.setConverter(TRANSPORT_CONVERTER);
        serverModeCombo.getItems()
                .setAll(SonoBusServerMode.values());
        serverModeCombo.setConverter(SonoBusServerModeConverter.INSTANCE);
        headlessCombo.getItems()
                .setAll(Boolean.FALSE, Boolean.TRUE);
        headlessCombo.setConverter(HeadlessModeConverter.INSTANCE);
        PropertiesHelper.onChange(transportCombo, (oldValue, newValue) -> onFormChange());
        PropertiesHelper.onChange(mpmHostField.getEditor(), this::onFormChange);
        PropertiesHelper.onChange(mpmHostField, (oldValue, newValue) -> onHostSelection(mpmHostField, newValue));
        PropertiesHelper.onChange(mpmPortField, this::onFormChange);
        PropertiesHelper.onChange(passwordField, this::onFormChange);
        PropertiesHelper.onChange(sessionNameField, this::onFormChange);
        PropertiesHelper.onChange(sonoBusUsernameField, this::onFormChange);
        PropertiesHelper.onChange(sonoBusPublicHostField.getEditor(), this::onFormChange);
        PropertiesHelper.onChange(sonoBusPublicHostField, (oldValue, newValue) -> onHostSelection(sonoBusPublicHostField, newValue));
        PropertiesHelper.onChange(sonoBusExecutableField, this::onFormChange);
        PropertiesHelper.onChange(serverModeCombo, (oldValue, newValue) -> onFormChange());
        PropertiesHelper.onChange(launchSonoBusCheck, (oldValue, newValue) -> onFormChange());
        PropertiesHelper.onChange(headlessCombo, (oldValue, newValue) -> onFormChange());
    }

    public void initialize(ServerSettings current, String actionLabel) {
        initialize(current, actionLabel, List.of());
    }

    public void initialize(ServerSettings current, String actionLabel, List<String> hostHistory) {
        baseSettings = current == null ? new ServerSettings() : current.copy();
        if (actionLabel != null && !actionLabel.isBlank()) {
            getView().setActionLabel(actionLabel);
        }
        initializeHostCombo(mpmHostField, hostHistory, baseSettings.getMpmHost());
        transportCombo.setValue(baseSettings.getTransport() == null ? RemoteTransportMode.DIRECT : baseSettings.getTransport());
        initializeHostCombo(sonoBusPublicHostField, hostHistory, baseSettings.getSonoBusPublicHost());
        mpmPortField.setText(Integer.toString(baseSettings.getMpmPort()));
        passwordField.setText(baseSettings.getPassword() == null ? "" : baseSettings.getPassword());
        sessionNameField.setText(baseSettings.getSessionName() == null ? "" : baseSettings.getSessionName());
        sonoBusUsernameField.setText(baseSettings.getSonoBusUsername() == null ? "" : baseSettings.getSonoBusUsername());
        sonoBusExecutableField.setText(SonoBusService.resolveExecutable(baseSettings)
                .map(File::getAbsolutePath)
                .orElse(""));
        launchSonoBusCheck.setSelected(baseSettings.isLaunchSonoBus());
        headlessCombo.setValue(baseSettings.isSonoBusHeadless());
        serverModeCombo.setValue(baseSettings.getSonoBusServerMode() == null
                ? SonoBusServerMode.PUBLIC
                : baseSettings.getSonoBusServerMode());
        onFormChange();
    }

    private void onFormChange() {
        getModel().updateFromDraft(
                hostText(mpmHostField),
                mpmPortField.getText(),
                passwordField.getText(),
                sessionNameField.getText(),
                launchSonoBusCheck.isSelected(),
                Boolean.TRUE.equals(headlessCombo.getValue()),
                sonoBusUsernameField.getText(),
                sonoBusExecutableField.getText(),
                currentServerMode(),
                hostText(sonoBusPublicHostField),
                currentTransport());
        updateComputedFields();
    }

    private RemoteTransportMode currentTransport() {
        RemoteTransportMode mode = transportCombo.getValue();
        return mode == null ? RemoteTransportMode.DIRECT : mode;
    }

    private SonoBusServerMode currentServerMode() {
        SonoBusServerMode mode = serverModeCombo.getValue();
        return mode == null ? SonoBusServerMode.PUBLIC : mode;
    }

    private void updateComputedFields() {
        Integer port = parsePort(mpmPortField.getText());
        if (port != null) {
            apiPortField.setText(Integer.toString(port + 1));
            sonoBusUdpPortField.setText(Integer.toString(port + 2));
        } else {
            apiPortField.setText("");
            sonoBusUdpPortField.setText("");
        }
        if (currentServerMode() == SonoBusServerMode.PUBLIC) {
            sonoBusServerField.setText(SonoBusLaunchSettings.PUBLIC_SONOBUS_SERVER);
        } else if (currentTransport() == RemoteTransportMode.WEBSOCKET) {
            sonoBusServerField.setText(SonoBusLaunchSettings.PRIVATE_LOCAL_SONOBUS_SERVER);
        } else {
            String host = hostText(mpmHostField).trim();
            sonoBusServerField.setText((host.isEmpty()
                    ? "127.0.0.1"
                    : host) + ":" + SonoBusLaunchSettings.PRIVATE_SONOBUS_PORT);
        }
    }

    private void onHostSelection(ComboBox<String> combo, String newValue) {
        if (newValue != null && combo.getEditor() != null) {
            combo.getEditor()
                    .setText(newValue);
        }
        onFormChange();
    }

    private static void initializeHostCombo(ComboBox<String> combo, List<String> hostHistory, String currentValue) {
        List<String> items = new ArrayList<>();
        if (hostHistory != null) {
            for (String host : hostHistory) {
                if (host != null && !host.isBlank() && !containsIgnoreCase(items, host.trim())) {
                    items.add(host.trim());
                }
            }
        }
        String current = currentValue == null ? "" : currentValue.trim();
        if (!current.isEmpty() && !containsIgnoreCase(items, current)) {
            items.add(0, current);
        }
        combo.setItems(FXCollections.observableArrayList(items));
        combo.setValue(current.isEmpty() ? null : current);
        combo.getEditor()
                .setText(current);
    }

    private static String hostText(ComboBox<String> combo) {
        if (combo == null) {
            return "";
        }
        String text = combo.getEditor() == null ? null : combo.getEditor()
                .getText();
        if (text == null) {
            text = combo.getValue();
        }
        return text == null ? "" : text;
    }

    private static boolean containsIgnoreCase(List<String> values, String value) {
        return values.stream()
                .anyMatch(existing -> existing.equalsIgnoreCase(value));
    }

    private Integer parsePort(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            int port = Integer.parseInt(value.trim());
            return port >= 1 && port <= ServerSettingsModel.MAX_MPM_PORT ? port : null;
        } catch (NumberFormatException e) {
            return null;
        }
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
