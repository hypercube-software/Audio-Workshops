package com.hypercube.mpm.javafx.widgets.dialog.ports;

import com.hypercube.mpm.config.ConfigurationService;
import com.hypercube.mpm.javafx.widgets.dialog.generic.GenericDialogController;
import com.hypercube.mpm.javafx.widgets.dialog.remote.RemoteAccess;
import com.hypercube.mpm.javafx.widgets.dialog.remote.RemoteAccessDialogController;
import com.hypercube.util.javafx.controller.DialogController;
import com.hypercube.util.javafx.controller.JavaFXSpringController;
import com.hypercube.workshop.midiworkshop.api.ports.local.in.MidiInPort;
import com.hypercube.workshop.midiworkshop.api.ports.local.out.MidiOutPort;
import com.hypercube.workshop.midiworkshop.api.ports.remote.client.NetworkMidiOutPort;
import com.hypercube.workshop.midiworkshop.api.sysex.library.device.MidiDeviceDefinition;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.SelectionMode;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.cell.ComboBoxTableCell;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Slf4j
@JavaFXSpringController
public class DevicesPortsDialogController extends DialogController<DevicesPortsDialog, Void> {
    @Autowired
    ConfigurationService configurationService;

    @FXML
    TableView<MidiDeviceDefinition> deviceList;

    @FXML
    TableColumn<MidiDeviceDefinition, String> colName;
    @FXML
    TableColumn<MidiDeviceDefinition, String> colBrand;
    @FXML
    TableColumn<MidiDeviceDefinition, String> colMidiIn;
    @FXML
    TableColumn<MidiDeviceDefinition, String> colMidiOut;
    @FXML
    TableColumn<MidiDeviceDefinition, String> colDAWOut;
    @FXML
    TableColumn<MidiDeviceDefinition, String> colRemote;

    List<MidiDeviceDefinition> devices;

    /**
     * Devices edited by the user, so a device whose ports are all cleared is still saved.
     */
    private final Set<MidiDeviceDefinition> modifiedDevices = new HashSet<>();

    @FXML
    public void onSaveButton(ActionEvent event) {
        // Keep the previous behaviour: a device that is not plugged in only raises a warning,
        // the user can still save the configuration.
        validate();
        save();
        close();
    }

    @FXML
    public void onCancelButton(ActionEvent event) {
        close();
    }

    @Override
    public void onViewLoaded() {
        super.onViewLoaded();
        deviceList.getSelectionModel()
                .setSelectionMode(SelectionMode.MULTIPLE);
        var cfg = configurationService.getProjectConfiguration();
        List<String> midiInPorts = cfg.getMidiPortsManager()
                .getInputs()
                .stream()
                .map(MidiInPort::getName)
                .filter(name -> !NetworkMidiOutPort.isRemoteAddress(name))
                .toList();
        List<String> midiOutPorts = cfg.getMidiPortsManager()
                .getOutputs()
                .stream()
                .map(MidiOutPort::getName)
                .filter(name -> !NetworkMidiOutPort.isRemoteAddress(name))
                .toList();
        setUpColumn(colName, null, MidiDeviceDefinition::getDeviceName);
        setUpColumn(colBrand, null, MidiDeviceDefinition::getBrand);
        setUpColumn(colMidiIn, midiInPorts, device -> isRemote(device) ? null : device.getInputMidiDevice());
        setUpColumn(colMidiOut, midiOutPorts, device -> isRemote(device) ? null : device.getOutputMidiDevice());
        setUpColumn(colDAWOut, midiInPorts, MidiDeviceDefinition::getDawMidiDevice);
        colRemote.setCellValueFactory(cellData -> new SimpleStringProperty(remoteEndpoint(cellData.getValue())));
        colRemote.setEditable(false);

        devices = cfg.getMidiDeviceLibrary()
                .getDevices()
                .values()
                .stream()
                .sorted(Comparator.comparing(MidiDeviceDefinition::getBrand, Comparator.nullsLast(Comparator.naturalOrder()))
                        .thenComparing(MidiDeviceDefinition::getDeviceName, Comparator.nullsLast(Comparator.naturalOrder())))
                .toList();
        deviceList.setItems(FXCollections.observableArrayList(devices));
    }

    @FXML
    public void onConfigureRemote(ActionEvent event) {
        List<MidiDeviceDefinition> selected = List.copyOf(deviceList.getSelectionModel()
                .getSelectedItems());
        if (selected.isEmpty()) {
            return;
        }
        String endpoint = commonRemoteEndpoint(selected);
        String host = null;
        String port = null;
        if (endpoint != null) {
            String[] parts = endpoint.split(":", 2);
            host = parts[0];
            port = parts[1];
        }
        // A password is prefilled only for a single row: for a batch, the user types the shared one.
        String password = selected.size() == 1 ? selected.getFirst()
                .getRemotePassword() : null;
        RemoteAccessDialogController.ask(getDialogStage(), host, port, password)
                .ifPresent(access -> selected.forEach(device -> applyRemoteAccess(device, access)));
    }

    @FXML
    public void onRemoveRemote(ActionEvent event) {
        List.copyOf(deviceList.getSelectionModel()
                        .getSelectedItems())
                .stream()
                .filter(this::isRemote)
                .forEach(this::clearRemoteAccess);
    }

    private void applyRemoteAccess(MidiDeviceDefinition device, RemoteAccess access) {
        String previousDefinition = device.getOutputMidiDevice();
        String definition = NetworkMidiOutPort.remoteDefinition(access.host(), access.port(), device.getDeviceName());
        device.setInputMidiDevice(definition);
        device.setOutputMidiDevice(definition);
        device.setRemotePassword(access.password());
        var cfg = configurationService.getProjectConfiguration();
        cfg.getMidiDeviceLibrary()
                .applyRemoteAccess(device, previousDefinition);
        if (previousDefinition != null && NetworkMidiOutPort.isRemoteAddress(previousDefinition)) {
            // Close even when the endpoint is unchanged: the password may have been updated.
            cfg.getMidiPortsManager()
                    .closeOutput(previousDefinition);
        }
        modifiedDevices.add(device);
        deviceList.refresh();
    }

    private void clearRemoteAccess(MidiDeviceDefinition device) {
        String previousDefinition = device.getOutputMidiDevice();
        device.setInputMidiDevice(null);
        device.setOutputMidiDevice(null);
        device.setRemotePassword(null);
        if (previousDefinition != null) {
            var cfg = configurationService.getProjectConfiguration();
            cfg.getMidiDeviceLibrary()
                    .applyRemoteAccess(device, previousDefinition);
            cfg.getMidiPortsManager()
                    .closeOutput(previousDefinition);
        }
        modifiedDevices.add(device);
        deviceList.refresh();
    }

    private String commonRemoteEndpoint(List<MidiDeviceDefinition> selected) {
        Set<String> endpoints = selected.stream()
                .filter(this::isRemote)
                .map(device -> NetworkMidiOutPort.getRemoteEndpoint(device.getOutputMidiDevice()))
                .collect(Collectors.toSet());
        return endpoints.size() == 1 ? endpoints.iterator()
                .next() : null;
    }

    private void save() {
        devices.stream()
                .filter(device -> modifiedDevices.contains(device)
                        || device.getInputMidiDevice() != null
                        || device.getOutputMidiDevice() != null
                        || device.getDawMidiDevice() != null)
                .forEach(DevicePortsYaml::save);
    }

    private boolean validate() {
        var invalidDevices = devices.stream()
                .filter(this::hasInvalidPorts)
                .toList();
        if (!invalidDevices.isEmpty()) {
            GenericDialogController.warn("Configuration issue", """
                    Some devices use unknown Midi ports or an invalid remote endpoint.
                    This mean you didn't switch on those before starting this application,
                    or the remote server address is not valid.
                    You need to click on menu "Rescan MIDI Ports" to use them.
                    """);
            return false;
        }
        return true;
    }

    private boolean hasInvalidPorts(MidiDeviceDefinition device) {
        if (isRemote(device)) {
            return !isValidRemoteEndpoint(device);
        }
        var midiPortsManager = configurationService.getProjectConfiguration()
                .getMidiPortsManager();
        return (device.getInputMidiDevice() != null && midiPortsManager.getInput(device.getInputMidiDevice())
                .isEmpty())
                || (device.getOutputMidiDevice() != null && midiPortsManager.getOutput(device.getOutputMidiDevice())
                .isEmpty());
    }

    private boolean isValidRemoteEndpoint(MidiDeviceDefinition device) {
        String endpoint = NetworkMidiOutPort.getRemoteEndpoint(device.getOutputMidiDevice());
        if (endpoint == null) {
            return false;
        }
        String[] parts = endpoint.split(":", 2);
        try {
            int port = Integer.parseInt(parts[1]);
            return port >= 1 && port <= 65535;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    private boolean isRemote(MidiDeviceDefinition device) {
        return NetworkMidiOutPort.isRemoteAddress(device.getOutputMidiDevice());
    }

    private String remoteEndpoint(MidiDeviceDefinition device) {
        return isRemote(device) ? NetworkMidiOutPort.getRemoteEndpoint(device.getOutputMidiDevice()) : null;
    }

    private void onColumnEditCommit(TableColumn.CellEditEvent<MidiDeviceDefinition, String> event) {
        MidiDeviceDefinition device = event.getRowValue();
        String fieldName = (String) event.getTableColumn()
                .getUserData();
        String newValue = event.getNewValue();
        if (newValue == null || newValue.equals("<EMPTY>")) {
            newValue = null;
        }
        // A local MIDI In/Out and a remote access are mutually exclusive. The DAW port is a
        // separate local input and must not remove the remote access.
        if ((fieldName.equals("inputMidiDevice") || fieldName.equals("outputMidiDevice")) && isRemote(device)) {
            clearRemoteAccess(device);
        }
        switch (fieldName) {
            case "inputMidiDevice" -> device.setInputMidiDevice(newValue);
            case "outputMidiDevice" -> device.setOutputMidiDevice(newValue);
            case "dawMidiDevice" -> device.setDawMidiDevice(newValue);
        }
        modifiedDevices.add(device);
        deviceList.refresh();
    }

    private void setUpColumn(TableColumn<MidiDeviceDefinition, String> column, List<String> values, Function<MidiDeviceDefinition, String> getter) {
        column.setCellValueFactory(cellData -> new SimpleStringProperty(getter.apply(cellData.getValue())));
        if (values != null) {
            ArrayList<String> viewValues = new ArrayList<>(values);
            viewValues.add(0, "<EMPTY>");
            ObservableList<String> observableValues = FXCollections.observableArrayList(viewValues);
            column.setCellFactory(ComboBoxTableCell.forTableColumn(observableValues));
            column.setOnEditCommit(this::onColumnEditCommit);
        }
    }
}
