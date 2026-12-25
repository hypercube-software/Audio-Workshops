package com.hypercube.mpm.javafx.widgets.dialog.client;

import com.hypercube.mpm.app.SonoBusService;
import com.hypercube.mpm.config.ClientSettings;
import com.hypercube.mpm.config.SonoBusClientMode;
import com.hypercube.mpm.config.SonoBusJitterProfile;
import com.hypercube.mpm.config.SonoBusLaunchSettings;
import com.hypercube.mpm.config.SonoBusServerMode;
import com.hypercube.mpm.javafx.widgets.dialog.HeadlessModeConverter;
import com.hypercube.mpm.javafx.widgets.dialog.SonoBusClientModeConverter;
import com.hypercube.mpm.javafx.widgets.dialog.SonoBusJitterProfileConverter;
import com.hypercube.mpm.javafx.widgets.dialog.SonoBusServerModeConverter;
import com.hypercube.mpm.javafx.widgets.dialog.server.ServerSettingsDialogController;
import com.hypercube.util.javafx.controller.DialogController;
import com.hypercube.util.javafx.controller.DialogIcon;
import com.hypercube.util.javafx.controller.JavaFXSpringController;
import com.hypercube.util.javafx.model.ModelHelper;
import com.hypercube.util.javafx.view.properties.PropertiesHelper;
import com.hypercube.workshop.midiworkshop.api.ports.remote.client.transport.RemoteTransportMode;
import javafx.collections.FXCollections;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.stage.Window;
import javafx.util.StringConverter;
import lombok.Getter;
import lombok.Setter;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@JavaFXSpringController
public class ClientSettingsDialogController extends DialogController<ClientSettingsDialog, ClientSettingsModel> {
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
    TextField mpmPortField;
    @FXML
    ComboBox<RemoteTransportMode> transportCombo;
    @FXML
    ComboBox<String> webSocketHostField;
    @FXML
    TextField webSocketPortField;
    @FXML
    TextField webSocketPathField;
    @FXML
    CheckBox webSocketTlsCheck;
    @FXML
    ComboBox<SonoBusClientMode> sonoBusModeCombo;
    @FXML
    ComboBox<SonoBusJitterProfile> jitterProfileCombo;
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
        return ask(owner, current, List.of());
    }

    public static Optional<ClientSettings> ask(Window owner, ClientSettings current, List<String> hostHistory) {
        var dlg = DialogController.buildDialog(ClientSettingsDialog.class, owner, DialogIcon.NONE, true);
        dlg.initialize(current, hostHistory);
        dlg.showAndWait();
        return Optional.ofNullable(dlg.getResult());
    }

    @Override
    public void onViewLoaded() {
        super.onViewLoaded();
        setModel(ModelHelper.forgeMMVM(new ClientSettingsModel()));
        transportCombo.getItems()
                .setAll(RemoteTransportMode.values());
        transportCombo.setConverter(TRANSPORT_CONVERTER);
        sonoBusModeCombo.getItems()
                .setAll(SonoBusClientMode.values());
        sonoBusModeCombo.setConverter(SonoBusClientModeConverter.INSTANCE);
        jitterProfileCombo.getItems()
                .setAll(SonoBusJitterProfile.values());
        jitterProfileCombo.setConverter(SonoBusJitterProfileConverter.INSTANCE);
        serverModeCombo.getItems()
                .setAll(SonoBusServerMode.values());
        serverModeCombo.setConverter(SonoBusServerModeConverter.INSTANCE);
        headlessCombo.getItems()
                .setAll(Boolean.FALSE, Boolean.TRUE);
        headlessCombo.setConverter(HeadlessModeConverter.INSTANCE);
        PropertiesHelper.onChange(mpmHostField.getEditor(), this::onFormChange);
        PropertiesHelper.onChange(mpmHostField, (oldValue, newValue) -> onHostSelection(mpmHostField, newValue));
        PropertiesHelper.onChange(mpmPortField, this::onFormChange);
        PropertiesHelper.onChange(transportCombo, (oldValue, newValue) -> onFormChange());
        PropertiesHelper.onChange(webSocketHostField.getEditor(), this::onFormChange);
        PropertiesHelper.onChange(webSocketHostField, (oldValue, newValue) -> onHostSelection(webSocketHostField, newValue));
        PropertiesHelper.onChange(webSocketPortField, this::onFormChange);
        PropertiesHelper.onChange(webSocketPathField, this::onFormChange);
        PropertiesHelper.onChange(webSocketTlsCheck, (oldValue, newValue) -> onFormChange());
        PropertiesHelper.onChange(sonoBusModeCombo, (oldValue, newValue) -> onFormChange());
        PropertiesHelper.onChange(jitterProfileCombo, (oldValue, newValue) -> onFormChange());
        PropertiesHelper.onChange(serverModeCombo, (oldValue, newValue) -> onFormChange());
        PropertiesHelper.onChange(sessionNameField, this::onFormChange);
        PropertiesHelper.onChange(passwordField, this::onFormChange);
        PropertiesHelper.onChange(sonoBusUsernameField, this::onFormChange);
        PropertiesHelper.onChange(sonoBusExecutableField, this::onFormChange);
        PropertiesHelper.onChange(headlessCombo, (oldValue, newValue) -> onFormChange());
    }

    public void initialize(ClientSettings current) {
        initialize(current, List.of());
    }

    public void initialize(ClientSettings current, List<String> hostHistory) {
        baseSettings = current == null ? new ClientSettings() : current.copy();
        initializeHostCombo(mpmHostField, hostHistory, baseSettings.getMpmHost());
        mpmPortField.setText(Integer.toString(baseSettings.getMpmPort()));
        transportCombo.setValue(baseSettings.getTransport() == null ? RemoteTransportMode.DIRECT : baseSettings.getTransport());
        initializeHostCombo(webSocketHostField, hostHistory, baseSettings.getWebSocketHost());
        webSocketPortField.setText(Integer.toString(baseSettings.getWebSocketPort()));
        webSocketPathField.setText(baseSettings.getWebSocketPath() == null ? "/mpm" : baseSettings.getWebSocketPath());
        webSocketTlsCheck.setSelected(baseSettings.isWebSocketTls());
        sessionNameField.setText(baseSettings.getSessionName() == null ? "" : baseSettings.getSessionName());
        passwordField.setText(baseSettings.getPassword() == null ? "" : baseSettings.getPassword());
        sonoBusUsernameField.setText(baseSettings.getSonoBusUsername() == null ? "" : baseSettings.getSonoBusUsername());
        sonoBusExecutableField.setText(SonoBusService.resolveExecutable(baseSettings)
                .map(File::getAbsolutePath)
                .orElse(""));
        headlessCombo.setValue(baseSettings.isSonoBusHeadless());
        sonoBusModeCombo.setValue(baseSettings.getSonoBusMode() == null
                ? SonoBusClientMode.STANDALONE
                : baseSettings.getSonoBusMode());
        jitterProfileCombo.setValue(baseSettings.getSonoBusJitterProfile() == null
                ? SonoBusJitterProfile.LIVE
                : baseSettings.getSonoBusJitterProfile());
        serverModeCombo.setValue(baseSettings.getSonoBusServerMode() == null
                ? SonoBusServerMode.PUBLIC
                : baseSettings.getSonoBusServerMode());
        onFormChange();
    }

    private void onFormChange() {
        getModel().updateFromDraft(
                hostText(mpmHostField),
                mpmPortField.getText(),
                sessionNameField.getText(),
                passwordField.getText(),
                currentSonoBusMode(),
                currentServerMode(),
                sonoBusUsernameField.getText(),
                Boolean.TRUE.equals(headlessCombo.getValue()),
                sonoBusExecutableField.getText(),
                currentTransport(),
                hostText(webSocketHostField),
                webSocketPortField.getText(),
                webSocketPathField.getText(),
                webSocketTlsCheck.isSelected(),
                currentJitterProfile());
        updateComputedFields();
    }

    private SonoBusJitterProfile currentJitterProfile() {
        SonoBusJitterProfile profile = jitterProfileCombo.getValue();
        return profile == null ? SonoBusJitterProfile.LIVE : profile;
    }

    private RemoteTransportMode currentTransport() {
        RemoteTransportMode mode = transportCombo.getValue();
        return mode == null ? RemoteTransportMode.DIRECT : mode;
    }

    private SonoBusClientMode currentSonoBusMode() {
        SonoBusClientMode mode = sonoBusModeCombo.getValue();
        return mode == null ? SonoBusClientMode.STANDALONE : mode;
    }

    private SonoBusServerMode currentServerMode() {
        SonoBusServerMode mode = serverModeCombo.getValue();
        return mode == null ? SonoBusServerMode.PUBLIC : mode;
    }

    private void updateComputedFields() {
        Integer port = parsePort(mpmPortField.getText());
        if (port != null) {
            if (currentServerMode() == SonoBusServerMode.PRIVATE
                    && currentTransport() == RemoteTransportMode.WEBSOCKET) {
                sonoBusUdpPortField.setText(Integer.toString(baseSettings.getSonoBusTunnelPeerPort()
                        + baseSettings.getSonoBusTunnelMaxPeerPorts()));
            } else {
                sonoBusUdpPortField.setText(Integer.toString(port + 2));
            }
        } else {
            sonoBusUdpPortField.setText("");
        }
        if (currentServerMode() == SonoBusServerMode.PUBLIC) {
            sonoBusServerField.setText(SonoBusLaunchSettings.PUBLIC_SONOBUS_SERVER);
        } else if (currentTransport() == RemoteTransportMode.WEBSOCKET) {
            sonoBusServerField.setText("127.0.0.1:" + ClientSettings.DEFAULT_SONOBUS_TUNNEL_LOCAL_PORT);
        } else {
            String host = hostText(mpmHostField).trim();
            sonoBusServerField.setText(host.isEmpty()
                    ? ""
                    : host + ":" + SonoBusLaunchSettings.PRIVATE_SONOBUS_PORT);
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
                if (host != null && !host.isBlank() && containsIgnoreCase(items, host.trim())) {
                    continue;
                }
                if (host != null && !host.isBlank()) {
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
