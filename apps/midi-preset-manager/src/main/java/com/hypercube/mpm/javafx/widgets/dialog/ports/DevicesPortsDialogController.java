package com.hypercube.mpm.javafx.widgets.dialog.ports;

import com.hypercube.mpm.app.MidiPortsRefreshService;
import com.hypercube.mpm.app.RemoteClientSessionService;
import com.hypercube.mpm.config.ConfigurationService;
import com.hypercube.mpm.config.DeviceControllersYaml;
import com.hypercube.mpm.config.MpmSettingsService;
import com.hypercube.mpm.javafx.error.ApplicationError;
import com.hypercube.mpm.midi.MidiRouter;
import com.hypercube.mpm.midi.MidiRouter.MidiActivityDirection;
import com.hypercube.mpm.midi.MidiRouter.MidiActivityEvent;
import com.hypercube.mpm.javafx.widgets.dialog.generic.GenericDialogController;
import com.hypercube.mpm.javafx.widgets.dialog.remote.RemoteAccess;
import com.hypercube.mpm.javafx.widgets.dialog.remote.RemoteAccessDialogController;
import com.hypercube.util.javafx.controller.DialogController;
import com.hypercube.util.javafx.controller.JavaFXSpringController;
import com.hypercube.util.javafx.worker.LongWork;
import com.hypercube.workshop.midiworkshop.api.CustomMidiEvent;
import com.hypercube.workshop.midiworkshop.api.listener.MidiListener;
import com.hypercube.workshop.midiworkshop.api.ports.local.in.MidiInPort;
import com.hypercube.workshop.midiworkshop.api.ports.local.out.MidiOutPort;
import com.hypercube.workshop.midiworkshop.api.ports.remote.client.NetworkMidiOutPort;
import com.hypercube.workshop.midiworkshop.api.sysex.library.device.ControllerKey;
import com.hypercube.workshop.midiworkshop.api.sysex.library.device.MidiDeviceController;
import com.hypercube.workshop.midiworkshop.api.sysex.library.device.MidiDeviceDefinition;
import javafx.animation.PauseTransition;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.css.PseudoClass;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.ComboBoxBase;
import javafx.scene.control.IndexedCell;
import javafx.scene.control.Label;
import javafx.scene.control.SelectionMode;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextInputControl;
import javafx.scene.control.Tooltip;
import javafx.scene.control.cell.ComboBoxTableCell;
import javafx.scene.control.cell.TextFieldTableCell;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.control.skin.VirtualFlow;
import javafx.util.Duration;
import javafx.util.converter.DefaultStringConverter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;

import javax.sound.midi.ShortMessage;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.stream.Collectors;

@Slf4j
@JavaFXSpringController
public class DevicesPortsDialogController extends DialogController<DevicesPortsDialog, Void> {
    @Autowired
    ConfigurationService configurationService;
    @Autowired
    MpmSettingsService mpmSettingsService;
    @Autowired
    MidiPortsRefreshService midiPortsRefreshService;
    @Autowired
    MidiRouter midiRouter;
    @Autowired
    RemoteClientSessionService remoteClientSessionService;

    private static final PseudoClass FLASH = PseudoClass.getPseudoClass("flash");
    private static final double FLASH_DURATION_MILLIS = 200;

    private final ObservableList<String> midiInPortValues = FXCollections.observableArrayList();
    private final ObservableList<String> midiOutPortValues = FXCollections.observableArrayList();
    /**
     * Running flash timers, keyed by {@link #flashKey(MidiActivityDirection, String)}. Only touched on the FX thread.
     */
    private final Map<String, PauseTransition> flashes = new HashMap<>();
    private final Consumer<MidiActivityEvent> activityListener = this::onMidiActivity;
    /**
     * Local input ports opened while the dialog is shown, to flash their IN activity.
     */
    private final List<MidiInPort> activityInputs = new ArrayList<>();
    private final MidiListener activityInputListener = this::onActivityInput;

    @FXML
    TableView<MidiDeviceDefinition> deviceList;

    @FXML
    TableColumn<MidiDeviceDefinition, MidiDeviceDefinition> colActivity;
    @FXML
    TableColumn<MidiDeviceDefinition, Boolean> colLock;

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
    /**
     * Device names as loaded, to detect a rename performed in the dialog.
     */
    private final Map<MidiDeviceDefinition, String> originalNames = new IdentityHashMap<>();
    /**
     * User devices renamed to an existing device name and accepted for merging. The key is
     * removed from the dialog and its ports are copied into the existing device on save.
     */
    final Map<MidiDeviceDefinition, MidiDeviceDefinition> pendingMerges = new IdentityHashMap<>();

    @FXML
    public void onSaveButton(ActionEvent event) {
        // A cell editor still active when the button is clicked has not fired its edit commit yet:
        // commit it first so the selected port is saved.
        commitPendingCellEdit();
        // Keep the previous behaviour: a device that is not plugged in only raises a warning,
        // the user can still save the configuration.
        validate();
        save();
        runLongTask(new LongWork<Void>("refreshMidiPortsAfterSave", () -> {
            midiPortsRefreshService.refreshLibraryState();
            return null;
        }));
        close();
    }

    @SuppressWarnings("unchecked")
    private void commitPendingCellEdit() {
        for (Node node : List.copyOf(deviceList.lookupAll(".table-cell"))) {
            if (!(node instanceof TableCell<?, ?> rawCell) || !rawCell.isEditing() || rawCell.getTableColumn() == null) {
                continue;
            }
            Node editor = rawCell.lookup(".combo-box");
            if (editor == null) {
                editor = rawCell.lookup(".text-field");
            }
            TableCell<MidiDeviceDefinition, String> cell = (TableCell<MidiDeviceDefinition, String>) rawCell;
            if (editor instanceof ComboBoxBase<?> combo) {
                Object value = combo.getValue();
                cell.commitEdit(value == null ? null : value.toString());
            } else if (editor instanceof TextInputControl text) {
                cell.commitEdit(text.getText());
            }
        }
    }

    @FXML
    public void onCancelButton(ActionEvent event) {
        close();
    }

    @FXML
    public void onRescanPorts(ActionEvent event) {
        runLongTask(new LongWork<Void>("rescanMidiPorts", () -> {
            midiPortsRefreshService.refresh();
            releaseActivityInputs();
            listenActivityInputs();
            runOnJavaFXThread(() -> {
                refreshPortValues();
                deviceList.refresh();
            });
            return null;
        }));
    }

    private void refreshPortValues() {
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
        midiInPortValues.setAll(portChoices(midiInPorts));
        midiOutPortValues.setAll(portChoices(midiOutPorts));
    }

    private List<String> portChoices(List<String> ports) {
        List<String> choices = new ArrayList<>();
        choices.add("<EMPTY>");
        choices.addAll(ports);
        return choices;
    }

    @Override
    public void onViewLoaded() {
        super.onViewLoaded();
        deviceList.getSelectionModel()
                .setSelectionMode(SelectionMode.MULTIPLE);
        deviceList.setFixedCellSize(24);
        var cfg = configurationService.getProjectConfiguration();
        refreshPortValues();
        setUpActivityColumn();
        setUpLockColumn();
        if (midiRouter != null) {
            midiRouter.addActivityListener(activityListener);
            listenActivityInputs();
        }
        setUpColumn(colName, null, MidiDeviceDefinition::getDeviceName);
        setUpColumn(colBrand, null, MidiDeviceDefinition::getBrand);
        setUpUserOnlyTextEditing(colName);
        setUpUserOnlyTextEditing(colBrand);
        setUpColumn(colMidiIn, midiInPortValues, device -> isRemote(device) ? null : device.getInputMidiDevice());
        setUpColumn(colMidiOut, midiOutPortValues, device -> isRemote(device) ? null : device.getOutputMidiDevice());
        setUpColumn(colDAWOut, midiInPortValues, MidiDeviceDefinition::getDawMidiDevice);
        colRemote.setCellValueFactory(cellData -> new SimpleStringProperty(remoteEndpoint(cellData.getValue())));
        colRemote.setEditable(false);

        devices = new ArrayList<>(cfg.getMidiDeviceLibrary()
                .getDevices()
                .values()
                .stream()
                .sorted(Comparator.comparing(MidiDeviceDefinition::getBrand, Comparator.nullsLast(Comparator.naturalOrder()))
                        .thenComparing(MidiDeviceDefinition::getDeviceName, Comparator.nullsLast(Comparator.naturalOrder())))
                .toList());
        devices.forEach(device -> originalNames.put(device, device.getDeviceName()));
        deviceList.setItems(FXCollections.observableArrayList(devices));
    }

    @Override
    public void close() {
        if (midiRouter != null) {
            midiRouter.removeActivityListener(activityListener);
        }
        releaseActivityInputs();
        flashes.values()
                .forEach(PauseTransition::stop);
        flashes.clear();
        super.close();
    }

    /**
     * Best effort: opens every local input port (remote endpoints excluded) so their activity is shown while the
     * dialog is open. A port that cannot be opened (for example, already in use elsewhere) is skipped.
     */
    private void listenActivityInputs() {
        var cfg = configurationService.getProjectConfiguration();
        for (MidiInPort input : cfg.getMidiPortsManager()
                .getInputs()) {
            if (NetworkMidiOutPort.isRemoteAddress(input.getName())) {
                continue;
            }
            try {
                input.open();
            } catch (RuntimeException e) {
                log.warn("MIDI input '{}' not listened for activity: {}", input.getName(), e.getMessage());
                continue;
            }
            try {
                input.addListener(activityInputListener);
                activityInputs.add(input);
            } catch (RuntimeException e) {
                log.warn("MIDI input '{}' not listened for activity: {}", input.getName(), e.getMessage());
                closeQuietly(input);
            }
        }
    }

    private void releaseActivityInputs() {
        for (MidiInPort input : activityInputs) {
            input.removeListener(activityInputListener);
            closeQuietly(input);
        }
        activityInputs.clear();
    }

    private void closeQuietly(MidiInPort input) {
        try {
            input.close();
        } catch (RuntimeException e) {
            log.warn("Unable to close MIDI input '{}'", input.getName(), e);
        }
    }

    private void onActivityInput(MidiInPort input, CustomMidiEvent event) {
        if (MidiRouter.isPerformanceMessage(event)) {
            onMidiActivity(new MidiActivityEvent(MidiActivityDirection.IN, input.getName()));
        }
        if (isNoteOnOrControlChange(event)) {
            String portName = input.getName();
            runLaterOnJavaFXThread(() -> selectDeviceOfInput(portName));
        }
    }

    private static boolean isNoteOnOrControlChange(CustomMidiEvent event) {
        byte[] data = event.getMessage()
                .getMessage();
        if (data.length < 2) {
            return false;
        }
        int command = data[0] & 0xF0;
        return command == ShortMessage.CONTROL_CHANGE
                || (command == ShortMessage.NOTE_ON && data.length > 2 && (data[2] & 0xFF) > 0);
    }

    /**
     * When the received port is an input selected in the main window, the device selected as output in the main
     * window is selected. Otherwise, the first row whose input port is the received port is selected.
     * The table only scrolls when the row is not visible.
     */
    private void selectDeviceOfInput(String portName) {
        var cfg = configurationService.getProjectConfiguration();
        boolean selectedInMainWindow = isSelectedInMainWindow(cfg, portName);
        String mainDevice = selectedInMainWindow ? cfg.getSelectedOutput() : null;
        if (selectedInMainWindow && mainDevice == null) {
            return;
        }
        var items = deviceList.getItems();
        for (int index = 0; index < items.size(); index++) {
            MidiDeviceDefinition device = items.get(index);
            boolean match = selectedInMainWindow
                    ? mainDevice.equals(device.getDeviceName())
                    : portName.equals(device.getInputMidiDevice());
            if (match) {
                deviceList.getSelectionModel()
                        .clearAndSelect(index);
                if (!isRowVisible(index)) {
                    deviceList.scrollTo(index);
                }
                return;
            }
        }
    }

    /**
     * The main window selects inputs either by port name or by device name.
     */
    private boolean isSelectedInMainWindow(com.hypercube.mpm.config.ProjectConfiguration cfg, String portName) {
        var library = cfg.getMidiDeviceLibrary();
        return Optional.ofNullable(cfg.getSelectedInputs())
                .orElse(List.of())
                .stream()
                .anyMatch(name -> name.equals(portName)
                        || library.getDevice(name)
                        .map(device -> portName.equals(device.getInputMidiDevice()))
                        .orElse(false));
    }

    private boolean isRowVisible(int index) {
        if (!(deviceList.lookup(".virtual-flow") instanceof VirtualFlow<?> flow)) {
            return false;
        }
        IndexedCell<?> first = flow.getFirstVisibleCell();
        IndexedCell<?> last = flow.getLastVisibleCell();
        return first != null && last != null && index >= first.getIndex() && index <= last.getIndex();
    }

    private void onMidiActivity(MidiActivityEvent event) {
        runLaterOnJavaFXThread(() -> flash(event));
    }

    private void flash(MidiActivityEvent event) {
        String key = flashKey(event.direction(), event.name());
        PauseTransition running = flashes.get(key);
        if (running != null) {
            running.playFromStart();
            return;
        }
        PauseTransition timer = new PauseTransition(Duration.millis(FLASH_DURATION_MILLIS));
        timer.setOnFinished(finished -> {
            flashes.remove(key);
            refreshActivityCells();
        });
        flashes.put(key, timer);
        timer.play();
        refreshActivityCells();
    }

    /**
     * Only the activity cells are updated: a full table refresh would close a port combo box being edited.
     */
    private void refreshActivityCells() {
        for (Node node : List.copyOf(deviceList.lookupAll(".activity-cell"))) {
            if (node instanceof ActivityCell cell) {
                cell.refreshActivity();
            }
        }
    }

    private static String flashKey(MidiActivityDirection direction, String name) {
        return direction.name() + "|" + name;
    }

    private boolean isFlashing(MidiActivityDirection direction, String name) {
        return name != null && flashes.containsKey(flashKey(direction, name));
    }

    private void setUpActivityColumn() {
        colActivity.setCellValueFactory(cellData -> new SimpleObjectProperty<>(cellData.getValue()));
        colActivity.setSortable(false);
        colActivity.setCellFactory(col -> new ActivityCell());
    }

    private void setUpLockColumn() {
        colLock.setCellValueFactory(cellData -> new SimpleBooleanProperty(isLocked(cellData.getValue())));
        colLock.setSortable(false);
        colLock.setCellFactory(col -> new TableCell<>() {
            private final Region lockIcon = new Region();

            {
                lockIcon.getStyleClass()
                        .addAll("icon-lock", "lock-icon");
                // TableCell may stretch a graphic: pin the icon to a small fixed size.
                // Keep the padlock's taller-than-wide ratio so it does not look stretched.
                lockIcon.setMinSize(9, 12);
                lockIcon.setPrefSize(9, 12);
                lockIcon.setMaxSize(9, 12);
                getStyleClass().add("lock-cell");
                setAlignment(Pos.CENTER);
            }

            @Override
            protected void updateItem(Boolean locked, boolean empty) {
                super.updateItem(locked, empty);
                if (empty || !Boolean.TRUE.equals(locked)) {
                    setGraphic(null);
                    setTooltip(null);
                } else {
                    setGraphic(lockIcon);
                    setTooltip(new Tooltip("Locked by the active remote session.\nStop the client to edit this device."));
                }
            }
        });
    }

    private boolean isLocked(MidiDeviceDefinition device) {
        return device != null && remoteClientSessionService != null
                && remoteClientSessionService.isRemoteDeviceLocked(device.getDeviceName());
    }

    private boolean isLockedCell(TableCell<?, ?> cell) {
        return cell.getTableRow() != null
                && cell.getTableRow()
                .getItem() instanceof MidiDeviceDefinition device
                && isLocked(device);
    }

    private void warnLockedDevices(List<MidiDeviceDefinition> locked) {
        if (locked.isEmpty()) {
            return;
        }
        String names = locked.stream()
                .map(MidiDeviceDefinition::getDeviceName)
                .sorted(String.CASE_INSENSITIVE_ORDER)
                .collect(Collectors.joining(", "));
        GenericDialogController.warn("Locked devices", """
                These devices are locked by the active remote session:
                %s

                Stop the client session to edit their MIDI ports.""".formatted(names));
    }

    private class ActivityCell extends TableCell<MidiDeviceDefinition, MidiDeviceDefinition> {
        private final VBox inItem = activityItem("IN");
        private final VBox outItem = activityItem("OUT");
        private final HBox icons = new HBox(6, inItem, outItem);

        ActivityCell() {
            getStyleClass().add("activity-cell");
            icons.setAlignment(Pos.CENTER);
        }

        @Override
        protected void updateItem(MidiDeviceDefinition device, boolean empty) {
            super.updateItem(device, empty);
            if (empty || device == null) {
                setGraphic(null);
                return;
            }
            setGraphic(icons);
            refreshActivity();
        }

        void refreshActivity() {
            MidiDeviceDefinition device = getItem();
            if (device == null) {
                return;
            }
            inItem.pseudoClassStateChanged(FLASH, isFlashing(MidiActivityDirection.IN, device.getInputMidiDevice()));
            outItem.pseudoClassStateChanged(FLASH, isFlashing(MidiActivityDirection.OUT, device.getDeviceName()));
        }
    }

    private static VBox activityItem(String caption) {
        Region icon = new Region();
        icon.getStyleClass()
                .addAll("icon-midi", "activity-icon");
        Label captionLabel = new Label(caption);
        captionLabel.getStyleClass()
                .add("activity-caption");
        VBox item = new VBox(0, icon, captionLabel);
        item.setAlignment(Pos.CENTER);
        item.setFillWidth(false);
        item.getStyleClass()
                .add("activity-item");
        return item;
    }

    @FXML
    public void onConfigureRemote(ActionEvent event) {
        List<MidiDeviceDefinition> selected = List.copyOf(deviceList.getSelectionModel()
                .getSelectedItems());
        if (selected.isEmpty()) {
            return;
        }
        List<MidiDeviceDefinition> locked = selected.stream()
                .filter(this::isLocked)
                .toList();
        if (!locked.isEmpty()) {
            warnLockedDevices(locked);
        }
        List<MidiDeviceDefinition> editable = selected.stream()
                .filter(device -> !isLocked(device))
                .toList();
        if (editable.isEmpty()) {
            return;
        }
        String endpoint = commonRemoteEndpoint(editable);
        String host = null;
        String port = null;
        if (endpoint != null) {
            String[] parts = endpoint.split(":", 2);
            host = parts[0];
            port = parts[1];
        }
        // A password is prefilled only for a single row: for a batch, the user types the shared one.
        String password = editable.size() == 1 ? editable.getFirst()
                .getRemotePassword() : null;
        RemoteAccessDialogController.ask(getDialogStage(), host, port, password)
                .ifPresent(access -> editable.forEach(device -> applyRemoteAccess(device, access)));
    }

    @FXML
    public void onRemoveRemote(ActionEvent event) {
        List<MidiDeviceDefinition> selected = List.copyOf(deviceList.getSelectionModel()
                .getSelectedItems());
        List<MidiDeviceDefinition> locked = selected.stream()
                .filter(this::isLocked)
                .toList();
        if (!locked.isEmpty()) {
            warnLockedDevices(locked);
        }
        selected.stream()
                .filter(device -> !isLocked(device))
                .filter(this::isRemote)
                .forEach(this::clearRemoteAccess);
    }

    private void applyRemoteAccess(MidiDeviceDefinition device, RemoteAccess access) {
        if (isLocked(device)) {
            return;
        }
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
        if (isLocked(device)) {
            return;
        }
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
        var cfg = configurationService.getProjectConfiguration();
        File libraryFolder = cfg.getMidiDeviceLibrary()
                .getLibraryFolder();
        if (libraryFolder == null) {
            libraryFolder = com.hypercube.mpm.config.MpmFolders.getDeviceLibraryFolder();
        }
        File finalLibraryFolder = libraryFolder;
        boolean renamed = false;
        List<MidiDeviceDefinition> devicesToSave = devices.stream()
                .filter(device -> !pendingMerges.containsKey(device))
                .filter(device -> !isLocked(device))
                .filter(device -> modifiedDevices.contains(device)
                        || device.getInputMidiDevice() != null
                        || device.getOutputMidiDevice() != null
                        || device.getDawMidiDevice() != null)
                .toList();
        for (MidiDeviceDefinition device : devicesToSave) {
            String oldName = originalNames.get(device);
            String newName = device.getDeviceName();
            if (oldName != null && !oldName.equals(newName)) {
                if (!DeviceControllersYaml.isUserOnlyDevice(device)) {
                    // Factory devices cannot be renamed: restore the loaded name defensively.
                    device.setDeviceName(oldName);
                } else {
                    renameUserOnlyDevice(device, oldName, newName, cfg);
                    originalNames.put(device, newName);
                    renamed = true;
                }
            }
            DevicePortsYaml.save(device, finalLibraryFolder);
        }
        boolean merged = applyPendingMerges(cfg, finalLibraryFolder);
        if (renamed || merged) {
            configurationService.saveConfig();
        }
    }

    boolean applyPendingMerges(com.hypercube.mpm.config.ProjectConfiguration cfg, File libraryFolder) {
        if (pendingMerges.isEmpty()) {
            return false;
        }
        boolean merged = false;
        for (Map.Entry<MidiDeviceDefinition, MidiDeviceDefinition> entry : pendingMerges.entrySet()) {
            MidiDeviceDefinition source = entry.getKey();
            MidiDeviceDefinition target = entry.getValue();
            copySetPorts(source, target);
            DevicePortsYaml.save(target, libraryFolder);
            Map<String, String> controllerRenames = mergeControllers(source, target);
            File sourceFile = source.getDefinitionFile();
            if (sourceFile != null && sourceFile.exists()) {
                try {
                    Files.deleteIfExists(sourceFile.toPath());
                } catch (IOException e) {
                    throw new ApplicationError(e);
                }
            }
            String sourceName = originalNames.getOrDefault(source, source.getDeviceName());
            String targetName = target.getDeviceName();
            cfg.getMidiDeviceLibrary()
                    .getDevices()
                    .remove(sourceName);
            cfg.getMidiDeviceLibrary()
                    .getDevices()
                    .remove(source.getDeviceName());
            cfg.mergeDevice(sourceName, targetName);
            mpmSettingsService.mergeDeviceInMatrices(sourceName, targetName, controllerRenames);
            merged = true;
        }
        pendingMerges.clear();
        return merged;
    }

    private Map<String, String> mergeControllers(MidiDeviceDefinition source, MidiDeviceDefinition target) {
        Map<String, String> renames = new LinkedHashMap<>();
        if (source.getControllers() == null || source.getControllers()
                .isEmpty()) {
            return renames;
        }
        LinkedHashMap<ControllerKey, MidiDeviceController> merged = new LinkedHashMap<>();
        if (target.getControllers() != null) {
            target.getControllers()
                    .forEach(controller -> {
                        if (controller != null) {
                            merged.put(controller.getKey(), controller);
                        }
                    });
        }
        List<MidiDeviceController> additions = new ArrayList<>();
        for (MidiDeviceController controller : source.getControllers()) {
            if (controller == null) {
                continue;
            }
            MidiDeviceController existing = merged.get(controller.getKey());
            if (existing == null) {
                merged.put(controller.getKey(), controller);
                additions.add(controller);
            } else if (!Objects.equals(existing.getName(), controller.getName())) {
                renames.put(controller.getName(), existing.getName());
            }
        }
        if (!additions.isEmpty()) {
            target.setControllers(new ArrayList<>(merged.values()));
            DeviceControllersYaml.saveOverrides(target, additions);
        }
        return renames;
    }

    private void copySetPorts(MidiDeviceDefinition source, MidiDeviceDefinition target) {
        if (isSet(source.getInputMidiDevice())) {
            target.setInputMidiDevice(source.getInputMidiDevice());
        }
        if (isSet(source.getOutputMidiDevice())) {
            target.setOutputMidiDevice(source.getOutputMidiDevice());
        }
        if (isSet(source.getDawMidiDevice())) {
            target.setDawMidiDevice(source.getDawMidiDevice());
        }
        if (isSet(source.getRemotePassword())) {
            target.setRemotePassword(source.getRemotePassword());
        }
    }

    private boolean isSet(String value) {
        return value != null && !value.isBlank();
    }

    private void renameUserOnlyDevice(MidiDeviceDefinition device, String oldName, String newName, com.hypercube.mpm.config.ProjectConfiguration cfg) {
        File oldFile = device.getDefinitionFile();
        if (oldFile != null) {
            String lowerName = oldFile.getName()
                    .toLowerCase(Locale.ROOT);
            String suffix = lowerName.endsWith("-user.yaml") ? "-user.yaml" : "-user.yml";
            File newFile = new File(oldFile.getParentFile(), newName + suffix);
            if (!oldFile.toPath()
                    .normalize()
                    .equals(newFile.toPath()
                            .normalize())) {
                try {
                    if (oldFile.exists()) {
                        Files.move(oldFile.toPath(), newFile.toPath(), StandardCopyOption.REPLACE_EXISTING);
                    }
                } catch (IOException e) {
                    throw new ApplicationError(e);
                }
                device.setDefinitionFile(newFile);
            }
        }
        cfg.getMidiDeviceLibrary()
                .getDevices()
                .remove(oldName);
        cfg.getMidiDeviceLibrary()
                .getDevices()
                .put(newName, device);
        cfg.renameDevice(oldName, newName);
        mpmSettingsService.renameDeviceInMatrices(oldName, newName);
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
        if (isLocked(device)) {
            deviceList.refresh();
            return;
        }
        String fieldName = (String) event.getTableColumn()
                .getUserData();
        String newValue = event.getNewValue();
        if (newValue == null || newValue.equals("<EMPTY>")) {
            newValue = null;
        }
        if (fieldName.equals("brand") || fieldName.equals("deviceName")) {
            if (!DeviceControllersYaml.isUserOnlyDevice(device)) {
                // Name and brand of a factory device are read-only.
                deviceList.refresh();
                return;
            }
        }
        if (fieldName.equals("deviceName")) {
            String candidate = newValue == null ? "" : newValue.trim();
            if (candidate.isEmpty() || candidate.matches(".*[<>:\"/\\\\|?*\\p{Cntrl}].*")) {
                GenericDialogController.warn("Invalid device name", "The device name cannot be empty or contain file name characters.");
                deviceList.refresh();
                return;
            }
            MidiDeviceDefinition existing = devices.stream()
                    .filter(other -> other != device && candidate.equalsIgnoreCase(other.getDeviceName()))
                    .findFirst()
                    .orElse(null);
            if (existing != null) {
                String existingName = existing.getDeviceName();
                boolean merge = GenericDialogController.ask("Device already exists", """
                        A device named "%s" already exists.
                        Merge "%s" into "%s"? The existing device will receive the ports of "%s" when they are set."""
                        .formatted(existingName, device.getDeviceName(), existingName, device.getDeviceName()));
                if (!merge) {
                    deviceList.refresh();
                    return;
                }
                pendingMerges.put(device, existing);
                copySetPorts(device, existing);
                modifiedDevices.add(existing);
                devices.remove(device);
                deviceList.getItems()
                        .remove(device);
                deviceList.refresh();
                return;
            }
            device.setDeviceName(candidate);
            modifiedDevices.add(device);
            deviceList.refresh();
            return;
        }
        // A local MIDI In/Out and a remote access are mutually exclusive. The DAW port is a
        // separate local input and must not remove the remote access.
        if ((fieldName.equals("inputMidiDevice") || fieldName.equals("outputMidiDevice")) && isRemote(device)) {
            clearRemoteAccess(device);
        }
        switch (fieldName) {
            case "brand" -> {
                String candidate = newValue == null ? "" : newValue.trim();
                String previousBrand = device.getBrand() == null ? "" : device.getBrand();
                if (!candidate.equalsIgnoreCase(previousBrand) && !confirmBrandFolderCreation(candidate)) {
                    deviceList.refresh();
                    return;
                }
                device.setBrand(candidate);
            }
            case "inputMidiDevice" -> device.setInputMidiDevice(newValue);
            case "outputMidiDevice" -> device.setOutputMidiDevice(newValue);
            case "dawMidiDevice" -> device.setDawMidiDevice(newValue);
        }
        modifiedDevices.add(device);
        deviceList.refresh();
    }

    private boolean confirmBrandFolderCreation(String brand) {
        if (brand == null || brand.isBlank()) {
            return true;
        }
        var cfg = configurationService.getProjectConfiguration();
        File libraryFolder = cfg.getMidiDeviceLibrary()
                .getLibraryFolder();
        if (libraryFolder == null) {
            libraryFolder = com.hypercube.mpm.config.MpmFolders.getDeviceLibraryFolder();
        }
        if (DevicePortsYaml.brandFolderExists(libraryFolder, brand)) {
            return true;
        }
        String folderName = DevicePortsYaml.sanitizeFolderName(brand);
        return GenericDialogController.ask("New brand folder", """
                The brand "%s" does not have a folder in the device library yet.
                Create the folder "%s"?""".formatted(brand, folderName));
    }

    private void bindEditorWidth(Region editor, TableCell<?, ?> cell) {
        if (editor == null) {
            return;
        }
        editor.prefWidthProperty()
                .unbind();
        editor.prefWidthProperty()
                .bind(cell.widthProperty());
        editor.setMinWidth(0);
        editor.setMaxWidth(Double.MAX_VALUE);
    }

    private void configureEditorCell(TableCell<?, ?> cell) {
        cell.editingProperty()
                .addListener((observable, wasEditing, isEditing) -> cell.setPadding(isEditing
                        ? Insets.EMPTY
                        : new Insets(4, 6, 4, 6)));
    }

    private void setUpUserOnlyTextEditing(TableColumn<MidiDeviceDefinition, String> column) {
        column.setCellFactory(col -> new TextFieldTableCell<>(new DefaultStringConverter()) {
            {
                configureEditorCell(this);
            }

            @Override
            public void startEdit() {
                if (getTableRow() != null
                        && getTableRow().getItem() instanceof MidiDeviceDefinition device
                        && DeviceControllersYaml.isUserOnlyDevice(device)
                        && !isLocked(device)) {
                    super.startEdit();
                    if (getGraphic() instanceof Region editor) {
                        bindEditorWidth(editor, this);
                    }
                }
            }

            @Override
            protected void layoutChildren() {
                super.layoutChildren();
                if (isEditing() && getGraphic() instanceof Region editor) {
                    setPadding(Insets.EMPTY);
                    editor.resizeRelocate(0, 0, getWidth(), getHeight());
                }
            }
        });
        column.setOnEditCommit(this::onColumnEditCommit);
    }

    private void setUpColumn(TableColumn<MidiDeviceDefinition, String> column, ObservableList<String> values, Function<MidiDeviceDefinition, String> getter) {
        column.setCellValueFactory(cellData -> new SimpleStringProperty(getter.apply(cellData.getValue())));
        if (values != null) {
            column.setCellFactory(col -> new ComboBoxTableCell<>(values) {
                {
                    configureEditorCell(this);
                }

                @Override
                public void startEdit() {
                    if (isLockedCell(this)) {
                        return;
                    }
                    super.startEdit();
                    if (getGraphic() instanceof Region editor) {
                        bindEditorWidth(editor, this);
                    }
                }

                @Override
                protected void layoutChildren() {
                    super.layoutChildren();
                    if (isEditing() && getGraphic() instanceof Region editor) {
                        setPadding(Insets.EMPTY);
                        editor.resizeRelocate(0, 0, getWidth(), getHeight());
                    }
                }
            });
            column.setOnEditCommit(this::onColumnEditCommit);
        }
    }
}
