package com.hypercube.mpm.javafx.widgets.dialog.modulation;

import com.hypercube.mpm.app.ModulationMatrixService;
import com.hypercube.mpm.javafx.widgets.button.IconButton;
import com.hypercube.mpm.javafx.widgets.dialog.generic.GenericDialogController;
import com.hypercube.mpm.javafx.widgets.filter.FilterTextInput;
import com.hypercube.mpm.midi.MidiControllerValueEvent;
import com.hypercube.mpm.midi.MidiLearnService;
import com.hypercube.mpm.midi.MidiRouter;
import com.hypercube.mpm.midi.ModulationBinding;
import com.hypercube.mpm.midi.ModulationMatrixDraft;
import com.hypercube.mpm.midi.ModulationMatrixKind;
import com.hypercube.mpm.midi.ModulationParameter;
import com.hypercube.util.javafx.controller.DialogController;
import com.hypercube.util.javafx.controller.JavaFXSpringController;
import com.hypercube.util.javafx.model.ModelHelper;
import com.hypercube.util.javafx.view.properties.PropertiesHelper;
import com.hypercube.util.javafx.worker.LongWork;
import com.hypercube.workshop.midiworkshop.api.sysex.library.device.ControllerKey;
import com.hypercube.workshop.midiworkshop.api.sysex.library.device.ControllerValueType;
import com.hypercube.workshop.midiworkshop.api.sysex.library.device.MidiDeviceController;
import javafx.beans.binding.Bindings;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.css.PseudoClass;
import javafx.event.ActionEvent;
import javafx.event.EventHandler;
import javafx.fxml.FXML;
import javafx.geometry.Bounds;
import javafx.geometry.Orientation;
import javafx.geometry.Pos;
import javafx.scene.Cursor;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.ContentDisplay;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.Label;
import javafx.scene.control.MenuItem;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.Tooltip;
import javafx.scene.input.ClipboardContent;
import javafx.scene.input.Dragboard;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.input.TransferMode;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;

@Slf4j
@JavaFXSpringController
public class ModulationMatrixDialogController extends DialogController<ModulationMatrixDialog, ModulationMatrixViewModel> {
    private static final String DRAG_PREFIX = "mpm-modulation-source:";
    private static final String DRAG_SEPARATOR = "\u0000";
    private static final PseudoClass PSEUDO_DROP_TARGET = PseudoClass.getPseudoClass("drop-target");
    private static final PseudoClass PSEUDO_HIGHLIGHTED = PseudoClass.getPseudoClass("highlighted");
    private static final PseudoClass PSEUDO_CAPTURING = PseudoClass.getPseudoClass("capturing");
    /**
     * Vertical mouse travel, in pixels, needed to sweep the full range of a target controller
     * while its Current value is being edited with a mouse drag.
     */
    private static final double TARGET_VALUE_DRAG_PIXELS = 256.0;
    /**
     * Right-button drags use a finer resolution: this factor multiplies the vertical travel
     * needed to sweep the full range.
     */
    private static final double TARGET_FINE_VALUE_DRAG_FACTOR = 10.0;

    @FXML
    TableView<ModulationParameterViewModel> sourceTable;
    @FXML
    TableColumn<ModulationParameterViewModel, String> sourceAssignedColumn;
    @FXML
    TableColumn<ModulationParameterViewModel, String> sourceNameColumn;
    @FXML
    TableColumn<ModulationParameterViewModel, String> sourceMinColumn;
    @FXML
    TableColumn<ModulationParameterViewModel, String> sourceMaxColumn;
    @FXML
    TableColumn<ModulationParameterViewModel, String> sourceCurrentColumn;
    @FXML
    TableView<ModulationTargetViewModel> targetTable;
    @FXML
    TableColumn<ModulationTargetViewModel, String> targetAssignedColumn;
    @FXML
    TableColumn<ModulationTargetViewModel, String> targetNameColumn;
    @FXML
    TableColumn<ModulationTargetViewModel, String> targetMinColumn;
    @FXML
    TableColumn<ModulationTargetViewModel, String> targetMaxColumn;
    @FXML
    TableColumn<ModulationTargetViewModel, String> targetCurrentColumn;
    @FXML
    TableColumn<ModulationTargetViewModel, String> targetBindingsColumn;
    @FXML
    FilterTextInput targetFilter;
    @FXML
    Label sourceTitle;
    @FXML
    IconButton saveButton;
    @FXML
    Label midiLearnStatus;
    @Autowired
    ModulationMatrixService modulationMatrixService;
    @Autowired
    MidiLearnService midiLearnService;
    @Autowired
    MidiRouter midiRouter;

    private String highlightedSourceKey;
    private FilteredList<ModulationTargetViewModel> filteredTargets;
    private String targetFilterText = "";
    private ModulationMatrixKind matrixKind = ModulationMatrixKind.INPUTS;
    private Set<String> sourceDeviceNames = new LinkedHashSet<>();
    private Set<String> targetDeviceNames = new LinkedHashSet<>();
    private Map<String, String> rawInputDevices = new LinkedHashMap<>();
    private boolean learning;
    private long learnGeneration;
    private Consumer<MidiControllerValueEvent> controllerValueListener;
    private ModulationTargetViewModel captureTarget;
    private TargetValueCell captureCell;
    private double captureStartScreenY;
    private boolean captureFine;
    private int captureStartValue;
    private int captureMinValue;
    private int captureMaxValue;
    private int captureLastValue;
    private Scene captureScene;
    private EventHandler<MouseEvent> captureMouseDraggedHandler;
    private EventHandler<MouseEvent> captureMouseReleasedHandler;
    private Cursor capturePreviousCursor;

    @Override
    public void onViewLoaded() {
        super.onViewLoaded();
        setModel(ModelHelper.forgeMMVM(new ModulationMatrixViewModel()));
        loadModel();
        configureSourceTable();
        configureTargetTable();
        sourceTable.setItems(sourceItems());
        refreshTargetTableItems();
        configureTargetFilter();
        PropertiesHelper.onChange(sourceTable.getSelectionModel()
                .selectedItemProperty(), (oldValue, newValue) -> onSourceSelected(newValue));
        ContextMenu sourceMenu = new ContextMenu();
        MenuItem renameSourceItem = new MenuItem("Rename...");
        renameSourceItem.setOnAction(event -> renameSource(sourceTable.getSelectionModel()
                .getSelectedItem()));
        sourceMenu.getItems()
                .add(renameSourceItem);
        sourceTable.setContextMenu(sourceMenu);
        sourceTable.setOnMouseClicked(event -> {
            if (event.getButton() == MouseButton.PRIMARY && event.getClickCount() == 2) {
                renameSource(sourceTable.getSelectionModel()
                        .getSelectedItem());
            }
        });
        ContextMenu targetMenu = new ContextMenu();
        MenuItem renameTargetItem = new MenuItem("Rename...");
        renameTargetItem.setOnAction(event -> renameTarget(targetTable.getSelectionModel()
                .getSelectedItem()));
        targetMenu.getItems()
                .add(renameTargetItem);
        targetTable.setContextMenu(targetMenu);
        targetTable.setOnMouseClicked(event -> {
            if (event.getButton() == MouseButton.PRIMARY && event.getClickCount() == 2) {
                renameTarget(targetTable.getSelectionModel()
                        .getSelectedItem());
            }
        });
        if (midiRouter != null) {
            controllerValueListener = this::onControllerValue;
            midiRouter.addControllerValueListener(controllerValueListener);
        }
        sourceTable.setOnDragDetected(event -> {
            ModulationParameterViewModel source = sourceTable.getSelectionModel()
                    .getSelectedItem();
            if (source == null) {
                return;
            }
            Dragboard dragboard = sourceTable.startDragAndDrop(TransferMode.COPY);
            ClipboardContent content = new ClipboardContent();
            ControllerKey sourceKey = source.getController()
                    .getKey();
            content.putString(DRAG_PREFIX + source.getDeviceName() + DRAG_SEPARATOR + sourceKey.type()
                    .name() + DRAG_SEPARATOR + sourceKey.identity());
            dragboard.setContent(content);
            event.consume();
        });
        startMidiLearn();
    }

    @FXML
    public void onSave(ActionEvent event) {
        stopMidiLearn();
        List<String> createdDevices;
        ModulationMatrixDraft draft = null;
        try {
            draft = buildDraftFromModel();
            createdDevices = modulationMatrixService.save(draft);
        } catch (RuntimeException e) {
            log.error("Unable to save modulation matrix", e);
            GenericDialogController.error("Unable to save modulation matrix", rootCauseMessage(e));
            if (draft != null) {
                try {
                    modulationMatrixService.preview(draft);
                } catch (RuntimeException previewError) {
                    log.warn("Unable to restore the matrix preview after a save failure", previewError);
                }
            }
            return;
        }
        close();
        if (createdDevices != null && !createdDevices.isEmpty()) {
            List<String> names = List.copyOf(createdDevices);
            // Show the notification once the modal matrix dialog has actually closed, otherwise
            // the new modal dialog stays hidden while the matrix showAndWait loop unwinds.
            runLaterOnJavaFXThread(() -> {
                String deviceList = names.stream()
                        .map(name -> "  - " + name)
                        .collect(java.util.stream.Collectors.joining("\n"));
                GenericDialogController.info("New devices created", """
                        No factory device corresponds to the following input ports, so new user devices were created:

                        %s

                        Please open "Midi Device Library" to rename them and assign a brand.
                        A new brand folder will be created in the library after confirmation.
                        """.formatted(deviceList));
            });
        }
    }

    @FXML
    public void onCancel(ActionEvent event) {
        close();
    }

    @Override
    public void close() {
        stopTargetValueCapture();
        stopMidiLearn();
        if (midiRouter != null && controllerValueListener != null) {
            midiRouter.removeControllerValueListener(controllerValueListener);
            controllerValueListener = null;
        }
        if (modulationMatrixService != null) {
            modulationMatrixService.cancelPreview();
        }
        super.close();
    }

    @SuppressWarnings("unchecked")
    private ObservableList<ModulationParameterViewModel> sourceItems() {
        return (ObservableList<ModulationParameterViewModel>) (List<?>) getModel().getSourceParameters();
    }

    private void configureSourceTable() {
        sourceAssignedColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(""));
        sourceAssignedColumn.setCellFactory(column -> new SourceIndicatorCell());
        sourceNameColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue()
                .getLabel()));
        sourceMinColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(Integer.toString(cell.getValue()
                .getController()
                .getMinValue())));
        sourceMaxColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(Integer.toString(cell.getValue()
                .getController()
                .getMaxValue())));
        sourceCurrentColumn.setCellValueFactory(cell -> cell.getValue()
                .currentValueProperty());
        sourceAssignedColumn.setSortable(false);
        sourceNameColumn.setSortable(false);
        sourceMinColumn.setSortable(false);
        sourceMaxColumn.setSortable(false);
        sourceCurrentColumn.setSortable(false);
        sourceTable.setPlaceholder(new Label("No source parameters"));
        sourceTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
    }

    private String typeLabel(MidiDeviceController controller) {
        ControllerValueType type = controller == null ? null : controller.getType();
        if (type == null) {
            return "";
        }
        return switch (type) {
            case CC -> "CC";
            case CC_MSB_LSB -> "CC 14b";
            case NRPN_MSB, NRPN_LSB -> "NRPN";
            case NRPN_MSB_LSB -> "NRPN 14b";
            case RPN_MSB, RPN_LSB -> "RPN";
            case RPN_MSB_LSB -> "RPN 14b";
            case SYSEX -> "SYS";
        };
    }

    private String typeStyleClass(MidiDeviceController controller) {
        ControllerValueType type = controller == null ? null : controller.getType();
        if (type == null) {
            return null;
        }
        return switch (type) {
            case CC -> "typeCc";
            case CC_MSB_LSB -> "typeCc14";
            case NRPN_MSB, NRPN_LSB -> "typeNrpn";
            case NRPN_MSB_LSB -> "typeNrpn14";
            case RPN_MSB, RPN_LSB -> "typeRpn";
            case RPN_MSB_LSB -> "typeRpn14";
            case SYSEX -> "typeSysex";
        };
    }

    @SuppressWarnings("unchecked")
    private ObservableList<ModulationTargetViewModel> targetItems() {
        return (ObservableList<ModulationTargetViewModel>) (List<?>) getModel().getTargets();
    }

    private void configureTargetTable() {
        targetAssignedColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(""));
        targetAssignedColumn.setCellFactory(column -> new TargetIndicatorCell());
        targetNameColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue()
                .getLabel()));
        targetMinColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(Integer.toString(cell.getValue()
                .getController()
                .getMinValue())));
        targetMaxColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(Integer.toString(cell.getValue()
                .getController()
                .getMaxValue())));
        targetCurrentColumn.setCellValueFactory(cell -> cell.getValue()
                .currentValueProperty());
        targetCurrentColumn.setCellFactory(column -> new TargetValueCell());
        targetBindingsColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(""));
        targetBindingsColumn.setCellFactory(column -> new TargetBindingsCell());
        targetAssignedColumn.setSortable(false);
        targetNameColumn.setSortable(false);
        targetMinColumn.setSortable(false);
        targetMaxColumn.setSortable(false);
        targetCurrentColumn.setSortable(false);
        targetBindingsColumn.setSortable(false);
        targetTable.setPlaceholder(new Label("No target parameters"));
        targetTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        targetTable.setRowFactory(table -> new TableRow<>() {
            {
                setOnDragOver(event -> {
                    if (parseDraggedSource(event.getDragboard())
                            .isPresent() && getItem() != null) {
                        event.acceptTransferModes(TransferMode.COPY);
                        pseudoClassStateChanged(PSEUDO_DROP_TARGET, true);
                    }
                    event.consume();
                });
                setOnDragExited(event -> {
                    pseudoClassStateChanged(PSEUDO_DROP_TARGET, false);
                    event.consume();
                });
                setOnDragDropped(event -> {
                    Optional<SourceRef> dragged = parseDraggedSource(event.getDragboard());
                    boolean success = dragged.isPresent()
                            && getItem() != null
                            && onBindingDropped(getItem(), dragged.get());
                    event.setDropCompleted(success);
                    pseudoClassStateChanged(PSEUDO_DROP_TARGET, false);
                    event.consume();
                });
            }
        });
    }

    private void configureTargetFilter() {
        String initialFilter = targetFilter.getText();
        targetFilterText = initialFilter == null ? "" : initialFilter;
        applyTargetFilter();
        PropertiesHelper.onChange(targetFilter.textProperty(), (oldValue, newValue) -> {
            targetFilterText = newValue == null ? "" : newValue;
            applyTargetFilter();
        });
    }

    private void refreshTargetTableItems() {
        filteredTargets = new FilteredList<>(targetItems(), this::matchesTargetFilter);
        targetTable.setItems(filteredTargets);
    }

    private void applyTargetFilter() {
        if (filteredTargets != null) {
            filteredTargets.setPredicate(this::matchesTargetFilter);
        }
    }

    private boolean matchesTargetFilter(ModulationTargetViewModel target) {
        if (target == null || targetFilterText == null || targetFilterText.isEmpty()) {
            return true;
        }
        String label = target.getLabel();
        if (label == null) {
            return false;
        }
        return label.toLowerCase(Locale.ROOT)
                .contains(targetFilterText.toLowerCase(Locale.ROOT));
    }

    private void onControllerValue(MidiControllerValueEvent event) {
        runLaterOnJavaFXThread(() -> {
            if (getModel() == null || event == null) {
                return;
            }
            if (event.sourceController() != null) {
                for (ModulationParameterViewModel source : getModel().getSourceParameters()) {
                    if (java.util.Objects.equals(event.sourceDeviceName(), source.getDeviceName())
                            && sameKey(source.getController(), event.sourceController()
                                    .getKey())) {
                        source.setCurrentValue(Integer.toString(event.sourceValue()));
                    }
                }
            }
            if (event.targetController() != null) {
                for (ModulationTargetViewModel target : getModel().getTargets()) {
                    if (java.util.Objects.equals(event.targetDeviceName(), target.getDeviceName())
                            && sameKey(target.getController(), event.targetController()
                                    .getKey())) {
                        target.setCurrentValue(Integer.toString(event.targetValue()));
                    }
                }
            }
        });
    }

    /**
     * Select which sources the dialog edits: the selected Inputs or the virtual DAW device.
     * Must be called before showing the dialog.
     */
    public void configure(ModulationMatrixKind kind) {
        stopTargetValueCapture();
        stopMidiLearn();
        matrixKind = kind == null ? ModulationMatrixKind.INPUTS : kind;
        loadModel();
        if (targetTable != null) {
            refreshTargetTableItems();
        }
        updateTitle();
        startMidiLearn();
    }

    @Override
    public void show() {
        updateTitle();
        super.show();
    }

    private void updateTitle() {
        setTitle(dialogTitle());
    }

    private String dialogTitle() {
        if (matrixKind == ModulationMatrixKind.DAW) {
            return "DAW modulation matrix";
        }
        String targetDevice = singleTargetDeviceName();
        return targetDevice == null ? "Modulation matrix" : targetDevice + " modulation matrix";
    }

    private String singleTargetDeviceName() {
        if (targetDeviceNames != null && targetDeviceNames.size() == 1) {
            return targetDeviceNames.iterator()
                    .next();
        }
        LinkedHashSet<String> names = new LinkedHashSet<>();
        if (getModel() != null && getModel().getTargets() != null) {
            getModel().getTargets()
                    .stream()
                    .map(ModulationTargetViewModel::getDeviceName)
                    .filter(name -> name != null && !name.isBlank())
                    .forEach(names::add);
        }
        return names.size() == 1 ? names.iterator()
                .next() : null;
    }

    private void loadModel() {
        try {
            populateModel(modulationMatrixService.loadDraft(matrixKind));
        } catch (RuntimeException e) {
            log.error("Unable to load modulation matrix", e);
            targetDeviceNames = new LinkedHashSet<>();
            getModel().setSummary("Unable to load modulation matrix: " + rootCauseMessage(e));
            getModel().setSavable(false);
            saveButton.setDisable(true);
        }
    }

    private void populateModel(ModulationMatrixDraft draft) {
        sourceDeviceNames = new LinkedHashSet<>(draft.sourceDevices());
        targetDeviceNames = new LinkedHashSet<>(draft.targetDevices());
        updateSourceTitle(draft);
        rawInputDevices = new LinkedHashMap<>(draft.rawInputDevices());
        Map<String, ModulationTargetViewModel> targetsByKey = new LinkedHashMap<>();
        List<ModulationTargetViewModel> targets = new ArrayList<>();
        for (ModulationParameter targetParameter : draft.targetParameters()) {
            ModulationTargetViewModel target = new ModulationTargetViewModel();
            target.setDeviceName(targetParameter.deviceName());
            target.setControllerName(targetParameter.controller()
                    .getName());
            // The target device is unique in this dialog, so its name is carried by the title.
            target.setLabel(targetParameter.controller()
                    .getName());
            target.setDetail(targetParameter.detail());
            target.setController(targetParameter.controller());
            targets.add(target);
            targetsByKey.put(parameterKey(targetParameter.deviceName(), targetParameter.controller()), target);
        }
        for (ModulationBinding binding : draft.bindings()) {
            String targetKey = parameterKey(binding.target()
                    .deviceName(), binding.target()
                    .controller());
            ModulationTargetViewModel target = targetsByKey.get(targetKey);
            if (target == null) {
                log.warn("Ignoring binding to unknown target parameter {}", binding.target()
                        .label());
                continue;
            }
            target.getBindings()
                    .add(toBindingViewModel(binding.source()));
        }
        List<ModulationParameterViewModel> sources = draft.sourceParameters()
                .stream()
                .map(this::toParameterViewModel)
                .toList();
        boolean savable = !draft.sourceParameters()
                .isEmpty() && !draft.targetParameters()
                        .isEmpty();
        getModel().setSummary(buildSummary(draft, savable));
        getModel().setSourceParameters(new ArrayList<>(sources));
        getModel().setTargets(new ArrayList<>(targets));
        getModel().setDirty(false);
        getModel().setSavable(savable);
        saveButton.setDisable(!savable);
        highlightedSourceKey = null;
    }

    private void updateSourceTitle(ModulationMatrixDraft draft) {
        if (sourceTitle == null) {
            return;
        }
        Set<String> names = new LinkedHashSet<>();
        if (draft.sourceDevices() != null) {
            draft.sourceDevices()
                    .stream()
                    .filter(name -> name != null && !name.isBlank())
                    .forEach(names::add);
        }
        if (names.isEmpty() && draft.sourceParameters() != null) {
            draft.sourceParameters()
                    .stream()
                    .map(ModulationParameter::deviceName)
                    .filter(name -> name != null && !name.isBlank())
                    .forEach(names::add);
        }
        if (names.isEmpty()) {
            sourceTitle.setText("Source");
        } else if (names.size() == 1) {
            sourceTitle.setText("Source: " + names.iterator()
                    .next());
        } else {
            sourceTitle.setText("Sources: " + String.join(", ", names));
        }
    }

    private String buildSummary(ModulationMatrixDraft draft, boolean savable) {
        if (savable) {
            return "%d source parameters, %d target parameters".formatted(
                    draft.sourceParameters()
                            .size(),
                    draft.targetParameters()
                            .size());
        }
        return "No controller parameters found in the device library.";
    }

    private ModulationParameterViewModel toParameterViewModel(ModulationParameter parameter) {
        ModulationParameterViewModel viewModel = new ModulationParameterViewModel();
        viewModel.setDeviceName(parameter.deviceName());
        viewModel.setControllerName(parameter.controller()
                .getName());
        // The source device is unique in this dialog, so its name is carried by the column title.
        viewModel.setLabel(parameter.controller()
                .getName());
        viewModel.setDetail(parameter.detail());
        viewModel.setController(parameter.controller());
        return viewModel;
    }

    private ModulationBindingViewModel toBindingViewModel(ModulationParameter source) {
        ModulationBindingViewModel viewModel = new ModulationBindingViewModel();
        viewModel.setSourceDeviceName(source.deviceName());
        viewModel.setSourceControllerName(source.controller()
                .getName());
        viewModel.setSourceLabel(source.controller()
                .getName());
        viewModel.setSourceController(source.controller());
        return viewModel;
    }

    private ModulationBindingViewModel toBindingViewModel(ModulationParameterViewModel source) {
        ModulationBindingViewModel viewModel = new ModulationBindingViewModel();
        viewModel.setSourceDeviceName(source.getDeviceName());
        viewModel.setSourceControllerName(source.getControllerName());
        viewModel.setSourceLabel(source.getLabel());
        viewModel.setSourceController(source.getController());
        return viewModel;
    }

    private ModulationMatrixDraft buildDraftFromModel() {
        ModulationMatrixViewModel model = getModel();
        List<ModulationParameter> targetParameters = new ArrayList<>();
        List<ModulationBinding> bindings = new ArrayList<>();
        for (ModulationTargetViewModel target : model.getTargets()) {
            ModulationParameter targetParameter = new ModulationParameter(target.getDeviceName(), target.getController());
            targetParameters.add(targetParameter);
            for (ModulationBindingViewModel binding : target.getBindings()) {
                ModulationParameter source = new ModulationParameter(binding.getSourceDeviceName(), binding.getSourceController());
                bindings.add(new ModulationBinding(source, targetParameter));
            }
        }
        List<ModulationParameter> sourceParameters = model.getSourceParameters()
                .stream()
                .map(source -> new ModulationParameter(source.getDeviceName(), source.getController()))
                .toList();
        return new ModulationMatrixDraft(
                sourceParameters,
                targetParameters,
                bindings,
                sourceDeviceNames,
                targetDeviceNames,
                rawInputDevices,
                matrixKind);
    }

    private void onSourceSelected(ModulationParameterViewModel selected) {
        if (selected == null || getModel() == null) {
            return;
        }
        String key = parameterKey(selected.getDeviceName(), selected.getController());
        boolean highlightChanged = !java.util.Objects.equals(highlightedSourceKey, key);
        highlightedSourceKey = key;
        if (highlightChanged) {
            targetTable.refresh();
        }
        scrollToTargetForSource(selected);
    }

    private void scrollToTargetForSource(ModulationParameterViewModel source) {
        if (source == null || getModel() == null) {
            return;
        }
        Optional<ModulationTargetViewModel> target = getModel().findTargetForSource(source);
        target.ifPresent(value -> {
            int index = targetTable.getItems()
                    .indexOf(value);
            if (index >= 0) {
                targetTable.getSelectionModel()
                        .select(index);
                scrollToIfNotVisible(targetTable, index);
            }
        });
    }

    private boolean onBindingDropped(ModulationTargetViewModel target, SourceRef draggedSource) {
        if (target == null || draggedSource == null) {
            return false;
        }
        ModulationParameterViewModel source = getModel().getSourceParameters()
                .stream()
                .filter(parameter -> draggedSource.deviceName()
                        .equals(parameter.getDeviceName())
                        && parameter.getController() != null
                        && draggedSource.controllerKey()
                                .equals(parameter.getController()
                                        .getKey()))
                .findFirst()
                .orElse(null);
        if (source == null) {
            return false;
        }
        getModel().addBinding(target, toBindingViewModel(source));
        sourceTable.refresh();
        targetTable.refresh();
        int index = targetTable.getItems()
                .indexOf(target);
        if (index >= 0) {
            targetTable.getSelectionModel()
                    .select(index);
            scrollToIfNotVisible(targetTable, index);
        }
        previewCurrentDraft();
        return true;
    }

    private void onRemoveBinding(ModulationTargetViewModel target, ModulationBindingViewModel binding) {
        if (target.getBindings()
                .remove(binding)) {
            getModel().setDirty(true);
            sourceTable.refresh();
            targetTable.refresh();
            previewCurrentDraft();
        }
    }

    private boolean hasBindingForSource(ModulationParameterViewModel source) {
        if (source == null || getModel() == null) {
            return false;
        }
        return getModel().getTargets()
                .stream()
                .anyMatch(target -> target.findBindingFrom(source.getDeviceName(), source.getController())
                        .isPresent());
    }

    // ------------------------------------------------------------------
    // Target Current value editing (left button drag)
    // ------------------------------------------------------------------
    static int valueFromDrag(int startValue, double startScreenY, double currentScreenY, int min, int max) {
        return valueFromDrag(startValue, startScreenY, currentScreenY, min, max, 1.0);
    }

    static int valueFromDrag(int startValue, double startScreenY, double currentScreenY, int min, int max, boolean fine) {
        return valueFromDrag(startValue, startScreenY, currentScreenY, min, max,
                fine ? TARGET_FINE_VALUE_DRAG_FACTOR : 1.0);
    }

    private static int valueFromDrag(int startValue, double startScreenY, double currentScreenY, int min, int max, double resolutionFactor) {
        if (max <= min) {
            return min;
        }
        double range = max - min;
        double delta = (startScreenY - currentScreenY) * range / (TARGET_VALUE_DRAG_PIXELS * resolutionFactor);
        int value = (int) Math.round(startValue + delta);
        return Math.max(min, Math.min(max, value));
    }

    private int initialTargetValue(ModulationTargetViewModel target, int min, int max) {
        if (target.getCurrentValue() == null || target.getCurrentValue()
                .isBlank()) {
            return min;
        }
        try {
            return Math.max(min, Math.min(max, Integer.parseInt(target.getCurrentValue()
                    .trim())));
        } catch (NumberFormatException e) {
            return min;
        }
    }

    private void beginTargetValueCapture(TargetValueCell cell, ModulationTargetViewModel target, double screenY, boolean fine) {
        if (target == null || target.getController() == null) {
            return;
        }
        stopTargetValueCapture();
        MidiDeviceController controller = target.getController();
        captureMinValue = controller.getMinValue();
        captureMaxValue = controller.getMaxValue();
        captureStartValue = initialTargetValue(target, captureMinValue, captureMaxValue);
        captureLastValue = captureStartValue;
        captureStartScreenY = screenY;
        captureFine = fine;
        captureTarget = target;
        captureCell = cell;
        cell.setCaptureActive(true);
        Scene scene = cell.getScene();
        if (scene == null) {
            scene = targetTable == null ? null : targetTable.getScene();
        }
        if (scene != null) {
            captureScene = scene;
            capturePreviousCursor = scene.getCursor();
            scene.setCursor(Cursor.V_RESIZE);
            captureMouseDraggedHandler = event -> {
                if (captureTarget == null) {
                    return;
                }
                // Do not stop here on button flags: JavaFX drag events can report stale flags.
                // The left-button release is handled by the dedicated filter below.
                int value = valueFromDrag(captureStartValue, captureStartScreenY, event.getScreenY(),
                        captureMinValue, captureMaxValue, captureFine);
                if (value != captureLastValue) {
                    captureLastValue = value;
                    applyTargetValue(captureTarget, value);
                }
                event.consume();
            };
            captureMouseReleasedHandler = event -> {
                if (captureTarget != null
                        && (event.getButton() == MouseButton.PRIMARY
                        || event.getButton() == MouseButton.SECONDARY
                        || event.getButton() == MouseButton.NONE)) {
                    stopTargetValueCapture();
                    event.consume();
                }
            };
            scene.addEventFilter(MouseEvent.MOUSE_DRAGGED, captureMouseDraggedHandler);
            scene.addEventFilter(MouseEvent.MOUSE_RELEASED, captureMouseReleasedHandler);
        }
    }

    private void applyTargetValue(ModulationTargetViewModel target, int value) {
        target.setCurrentValue(Integer.toString(value));
        if (midiRouter != null && target.getController() != null) {
            try {
                midiRouter.sendControllerValueToMainDestination(target.getController(), value);
            } catch (RuntimeException e) {
                log.error("Unable to send value {} to target controller '{}'", value, target.getLabel(), e);
            }
        } else {
            log.warn("Unable to send value {} to target controller '{}': MIDI router unavailable", value, target.getLabel());
        }
    }

    /**
     * Package-private entry point used by tests to simulate editing a target value.
     */
    void sendTargetValue(ModulationTargetViewModel target, int value) {
        if (target == null || target.getController() == null) {
            return;
        }
        int clamped = Math.max(target.getController()
                .getMinValue(), Math.min(target.getController()
                        .getMaxValue(), value));
        applyTargetValue(target, clamped);
    }

    private void stopTargetValueCapture() {
        if (captureCell != null) {
            captureCell.setCaptureActive(false);
        }
        if (captureScene != null) {
            if (captureMouseDraggedHandler != null) {
                captureScene.removeEventFilter(MouseEvent.MOUSE_DRAGGED, captureMouseDraggedHandler);
            }
            if (captureMouseReleasedHandler != null) {
                captureScene.removeEventFilter(MouseEvent.MOUSE_RELEASED, captureMouseReleasedHandler);
            }
            captureScene.setCursor(capturePreviousCursor == null ? Cursor.DEFAULT : capturePreviousCursor);
        }
        captureScene = null;
        captureMouseDraggedHandler = null;
        captureMouseReleasedHandler = null;
        capturePreviousCursor = null;
        captureCell = null;
        captureTarget = null;
        captureFine = false;
    }

    private final class TargetValueCell extends TableCell<ModulationTargetViewModel, String> {
        TargetValueCell() {
            getStyleClass().add("targetValueCell");
            // The Current value is edited by left-drag (full range) or right-drag (fine tuning);
            // the table context menu must not open from this cell.
            addEventFilter(javafx.scene.input.ContextMenuEvent.CONTEXT_MENU_REQUESTED, event -> event.consume());
            setOnMousePressed(event -> {
                if (event.getButton() == MouseButton.PRIMARY || event.getButton() == MouseButton.SECONDARY) {
                    ModulationTargetViewModel target = getTableRow() == null ? null : getTableRow().getItem();
                    if (target != null && target.getController() != null) {
                        beginTargetValueCapture(this, target, event.getScreenY(), event.getButton() == MouseButton.SECONDARY);
                        event.consume();
                    }
                }
            });
        }

        @Override
        protected void updateItem(String item, boolean empty) {
            super.updateItem(item, empty);
            ModulationTargetViewModel target = empty || getTableRow() == null ? null : getTableRow().getItem();
            if (target == null) {
                setText(null);
                return;
            }
            String value = target.getCurrentValue();
            setText(value == null ? "" : value);
        }

        void setCaptureActive(boolean active) {
            pseudoClassStateChanged(PSEUDO_CAPTURING, active);
        }
    }

    private final class SourceIndicatorCell extends TableCell<ModulationParameterViewModel, String> {
        private final Region dot = new Region();

        SourceIndicatorCell() {
            dot.getStyleClass()
                    .add("sourceBindingIndicator");
            setContentDisplay(ContentDisplay.GRAPHIC_ONLY);
        }

        @Override
        protected void updateItem(String item, boolean empty) {
            super.updateItem(item, empty);
            getStyleClass()
                    .removeAll("indicatorCell", "typeCc", "typeCc14", "typeNrpn", "typeNrpn14", "typeSysex");
            ModulationParameterViewModel source = empty || getTableRow() == null ? null : getTableRow().getItem();
            if (source == null) {
                setGraphic(null);
                setTooltip(null);
                return;
            }
            MidiDeviceController controller = source.getController();
            getStyleClass()
                    .add("indicatorCell");
            String colorClass = typeStyleClass(controller);
            if (colorClass != null) {
                getStyleClass()
                        .add(colorClass);
            }
            setTooltip(typeTooltip(controller));
            setGraphic(hasBindingForSource(source) ? dot : null);
        }
    }

    private final class TargetIndicatorCell extends TableCell<ModulationTargetViewModel, String> {
        TargetIndicatorCell() {
            setContentDisplay(ContentDisplay.GRAPHIC_ONLY);
        }

        @Override
        protected void updateItem(String item, boolean empty) {
            super.updateItem(item, empty);
            getStyleClass()
                    .removeAll("indicatorCell", "typeCc", "typeCc14", "typeNrpn", "typeNrpn14", "typeSysex");
            ModulationTargetViewModel target = empty || getTableRow() == null ? null : getTableRow().getItem();
            if (target == null) {
                setGraphic(null);
                setTooltip(null);
                return;
            }
            MidiDeviceController controller = target.getController();
            getStyleClass()
                    .add("indicatorCell");
            String colorClass = typeStyleClass(controller);
            if (colorClass != null) {
                getStyleClass()
                        .add(colorClass);
            }
            setTooltip(typeTooltip(controller));
            setGraphic(null);
        }
    }

    private Tooltip typeTooltip(MidiDeviceController controller) {
        if (controller == null) {
            return null;
        }
        return new Tooltip("%s %s [%d..%d]".formatted(
                controller.getType(),
                controller.getIdentity(),
                controller.getMinValue(),
                controller.getMaxValue()));
    }

    // ------------------------------------------------------------------
    // MIDI learn
    // ------------------------------------------------------------------
    private void startMidiLearn() {
        if (midiLearnService == null) {
            log.warn("MIDI learn service is not available");
            return;
        }
        long generation = ++learnGeneration;
        learning = true;
        getModel().setLearnStatus("MIDI learn: starting...");
        runLongTask(new LongWork<>("midiLearnStart", () -> {
            List<String> warnings;
            try {
                warnings = midiLearnService.start(this::onLearnedController, matrixKind);
            } catch (RuntimeException e) {
                log.warn("MIDI learn could not start", e);
                midiLearnService.stop();
                warnings = List.of("MIDI learn failed: " + rootCauseMessage(e));
            }
            List<String> finalWarnings = warnings;
            runLaterOnJavaFXThread(() -> {
                if (generation != learnGeneration) {
                    return;
                }
                if (!learning) {
                    midiLearnService.stop();
                    if (getModel() != null) {
                        getModel().setLearnStatus("");
                    }
                    return;
                }
                if (!midiLearnService.isRunning()) {
                    learning = false;
                    getModel().setLearnStatus("MIDI learn: unavailable");
                    return;
                }
                getModel().setLearnStatus("MIDI learn: listening");
            });
            return null;
        }));
    }

    private void stopMidiLearn() {
        boolean wasLearning = learning;
        learning = false;
        ++learnGeneration;
        if (midiLearnService != null) {
            midiLearnService.stop();
        }
        if (getModel() != null && (wasLearning || getModel().getLearnStatus() != null && !getModel().getLearnStatus()
                .isEmpty())) {
            getModel().setLearnStatus("");
        }
    }

    private void onLearnedController(MidiLearnService.LearnedController event) {
        runLaterOnJavaFXThread(() -> {
            if (learning && getModel() != null) {
                handleLearnedController(event);
            }
        });
    }

    private void handleLearnedController(MidiLearnService.LearnedController event) {
        String deviceName = event.deviceName();
        if (event.rawPort()) {
            rawInputDevices.putIfAbsent(deviceName, event.portName());
            sourceDeviceNames.add(deviceName);
        }
        ControllerKey key = event.controller()
                .getKey();
        boolean changed = event.role() == MidiLearnService.Role.SOURCE
                ? handleLearnedSource(deviceName, key, event.controller(), event.value())
                : handleLearnedTarget(deviceName, key, event.controller(), event.value());
        if (changed) {
            refreshSavableState();
            previewCurrentDraft();
        }
    }

    private void previewCurrentDraft() {
        if (modulationMatrixService == null) {
            return;
        }
        try {
            modulationMatrixService.preview(buildDraftFromModel());
        } catch (RuntimeException e) {
            log.warn("Unable to preview modulation matrix", e);
        }
    }

    private void refreshSavableState() {
        boolean savable = !getModel().getSourceParameters()
                .isEmpty() && !getModel().getTargets()
                        .isEmpty();
        getModel().setSavable(savable);
        saveButton.setDisable(!savable);
        if (savable) {
            getModel().setSummary("%d source parameters, %d target parameters".formatted(
                    getModel().getSourceParameters()
                            .size(),
                    getModel().getTargets()
                            .size()));
        }
    }

    private boolean handleLearnedSource(String deviceName, ControllerKey key, MidiDeviceController incoming, int value) {
        boolean inserted = false;
        ModulationParameterViewModel parameter = findSourceParameter(deviceName, key);
        if (parameter == null) {
            MidiDeviceController controller = resolveExistingOrCreateController(deviceName, key, incoming);
            parameter = toParameterViewModel(new ModulationParameter(deviceName, controller));
            insertSourceParameter(parameter);
            getModel().setDirty(true);
            inserted = true;
        }
        parameter.setCurrentValue(Integer.toString(value));
        selectSource(parameter);
        return inserted;
    }

    private boolean handleLearnedTarget(String deviceName, ControllerKey key, MidiDeviceController incoming, int value) {
        boolean inserted = false;
        ModulationTargetViewModel target = findTargetParameter(deviceName, key);
        if (target == null) {
            MidiDeviceController controller = resolveExistingOrCreateController(deviceName, key, incoming);
            target = new ModulationTargetViewModel();
            fillParameter(target, deviceName, controller);
            insertTargetParameter(target);
            getModel().setDirty(true);
            inserted = true;
        }
        target.setCurrentValue(Integer.toString(value));
        selectTarget(target);
        return inserted;
    }

    private ModulationParameterViewModel findSourceParameter(String deviceName, ControllerKey key) {
        return getModel().getSourceParameters()
                .stream()
                .filter(parameter -> deviceName.equals(parameter.getDeviceName())
                        && sameKey(parameter.getController(), key))
                .findFirst()
                .orElse(null);
    }

    private ModulationTargetViewModel findTargetParameter(String deviceName, ControllerKey key) {
        return getModel().getTargets()
                .stream()
                .filter(target -> deviceName.equals(target.getDeviceName())
                        && sameKey(target.getController(), key))
                .findFirst()
                .orElse(null);
    }

    private boolean sameKey(MidiDeviceController controller, ControllerKey key) {
        return controller != null && key != null && key.equals(controller.getKey());
    }

    /**
     * Reuse the controller already known for this device and key (for instance inserted in the
     * other list) so a device both source and target shares a single controller name.
     */
    private MidiDeviceController resolveExistingOrCreateController(String deviceName, ControllerKey key, MidiDeviceController incoming) {
        MidiDeviceController existing = findExistingController(deviceName, key);
        if (existing != null) {
            return existing;
        }
        String uniqueName = uniqueControllerName(deviceName, incoming.getKey(), incoming.getName());
        return uniqueName.equals(incoming.getName()) ? incoming : incoming.withName(uniqueName);
    }

    private MidiDeviceController findExistingController(String deviceName, ControllerKey key) {
        for (ModulationParameterViewModel parameter : getModel().getSourceParameters()) {
            if (deviceName.equals(parameter.getDeviceName()) && sameKey(parameter.getController(), key)) {
                return parameter.getController();
            }
        }
        for (ModulationTargetViewModel target : getModel().getTargets()) {
            if (deviceName.equals(target.getDeviceName()) && sameKey(target.getController(), key)) {
                return target.getController();
            }
        }
        return null;
    }

    private String uniqueControllerName(String deviceName, ControllerKey key, String baseName) {
        String candidate = baseName;
        int suffix = 2;
        while (isControllerNameUsed(deviceName, key, candidate, key.type())) {
            candidate = baseName + " (" + suffix++ + ")";
        }
        return candidate;
    }

    private boolean isControllerNameUsed(String deviceName, ControllerKey excludedKey, String name, ControllerValueType type) {
        for (ModulationParameterViewModel parameter : getModel().getSourceParameters()) {
            if (deviceName.equals(parameter.getDeviceName())
                    && (excludedKey == null || !sameKey(parameter.getController(), excludedKey))
                    && parameter.getController() != null
                    && parameter.getController()
                            .getType() == type
                    && name.equals(parameter.getControllerName())) {
                return true;
            }
        }
        for (ModulationTargetViewModel target : getModel().getTargets()) {
            if (deviceName.equals(target.getDeviceName())
                    && (excludedKey == null || !sameKey(target.getController(), excludedKey))
                    && target.getController() != null
                    && target.getController()
                            .getType() == type
                    && name.equals(target.getControllerName())) {
                return true;
            }
        }
        return false;
    }

    private void fillParameter(ModulationParameterViewModel parameter, String deviceName, MidiDeviceController controller) {
        ModulationParameter value = new ModulationParameter(deviceName, controller);
        parameter.setDeviceName(deviceName);
        parameter.setControllerName(controller.getName());
        parameter.setLabel(controller.getName());
        parameter.setDetail(value.detail());
        parameter.setController(controller);
    }

    private void fillParameter(ModulationTargetViewModel target, String deviceName, MidiDeviceController controller) {
        ModulationParameter value = new ModulationParameter(deviceName, controller);
        target.setDeviceName(deviceName);
        target.setControllerName(controller.getName());
        target.setLabel(controller.getName());
        target.setDetail(value.detail());
        target.setController(controller);
    }

    private void insertSourceParameter(ModulationParameterViewModel parameter) {
        List<ModulationParameterViewModel> list = getModel().getSourceParameters();
        int index = 0;
        while (index < list.size()
                && String.CASE_INSENSITIVE_ORDER.compare(list.get(index)
                        .getLabel(), parameter.getLabel()) <= 0) {
            index++;
        }
        list.add(index, parameter);
    }

    private void insertTargetParameter(ModulationTargetViewModel target) {
        List<ModulationTargetViewModel> list = getModel().getTargets();
        int index = 0;
        while (index < list.size()
                && String.CASE_INSENSITIVE_ORDER.compare(list.get(index)
                        .getLabel(), target.getLabel()) <= 0) {
            index++;
        }
        list.add(index, target);
    }

    private void selectSource(ModulationParameterViewModel parameter) {
        if (sourceTable.getSelectionModel()
                .getSelectedItem() == parameter) {
            return;
        }
        int index = sourceTable.getItems()
                .indexOf(parameter);
        if (index >= 0) {
            sourceTable.getSelectionModel()
                    .select(index);
            scrollToIfNotVisible(sourceTable, index);
        }
    }

    private void selectTarget(ModulationTargetViewModel target) {
        if (targetTable.getSelectionModel()
                .getSelectedItem() == target) {
            return;
        }
        int index = targetTable.getItems()
                .indexOf(target);
        if (index >= 0) {
            targetTable.getSelectionModel()
                    .select(index);
            scrollToIfNotVisible(targetTable, index);
        }
    }

    /**
     * Scroll only when the row is outside the visible viewport. JavaFX {@code scrollTo}
     * otherwise moves an already visible row to the top of the table.
     */

    private void scrollToIfNotVisible(TableView<?> table, int index) {
        if (table == null || index < 0 || index >= table.getItems()
                .size()) {
            return;
        }
        Bounds tableBounds = table.localToScene(table.getBoundsInLocal());
        if (tableBounds != null) {
            for (Node node : table.lookupAll(".table-row-cell")) {
                if (node instanceof TableRow<?> row && row.getIndex() == index && !row.isEmpty() && row.isVisible()) {
                    Bounds rowBounds = node.localToScene(node.getBoundsInLocal());
                    if (rowBounds != null && rowBounds.intersects(tableBounds)) {
                        return;
                    }
                }
            }
        }
        table.scrollTo(index);
    }

    // ------------------------------------------------------------------
    // Rename
    // ------------------------------------------------------------------
    public void renameSource(ModulationParameterViewModel parameter) {
        if (parameter == null) {
            return;
        }
        renameController(parameter.getDeviceName(), parameter.getController());
    }

    public void renameTarget(ModulationTargetViewModel target) {
        if (target == null) {
            return;
        }
        renameController(target.getDeviceName(), target.getController());
    }

    private void renameController(String deviceName, MidiDeviceController controller) {
        if (deviceName == null || controller == null) {
            return;
        }
        ControllerKey key = controller.getKey();
        String initial = controller.getName();
        while (true) {
            Optional<String> input = GenericDialogController.input("Rename controller", deviceName + ":", initial);
            if (input.isEmpty()) {
                return;
            }
            String candidate = input.get()
                    .trim();
            if (candidate.isEmpty()) {
                GenericDialogController.warn("Invalid name", "The controller name cannot be empty.");
                initial = "";
                continue;
            }
            if (isControllerNameUsed(deviceName, key, candidate, controller.getType())) {
                GenericDialogController.warn("Invalid name", "Another %s controller of '%s' is already named '%s'.".formatted(
                        controller.getType(), deviceName, candidate));
                initial = candidate;
                continue;
            }
            applyControllerRename(deviceName, key, controller, candidate);
            return;
        }
    }

    private void applyControllerRename(String deviceName, ControllerKey key, MidiDeviceController oldController, String newName) {
        MidiDeviceController renamed = oldController.withName(newName);
        for (ModulationParameterViewModel parameter : getModel().getSourceParameters()) {
            if (deviceName.equals(parameter.getDeviceName()) && sameKey(parameter.getController(), key)) {
                fillParameter(parameter, deviceName, renamed);
            }
        }
        for (ModulationTargetViewModel target : getModel().getTargets()) {
            if (deviceName.equals(target.getDeviceName()) && sameKey(target.getController(), key)) {
                fillParameter(target, deviceName, renamed);
            }
            for (ModulationBindingViewModel binding : target.getBindings()) {
                if (deviceName.equals(binding.getSourceDeviceName()) && sameKey(binding.getSourceController(), key)) {
                    binding.setSourceController(renamed);
                    binding.setSourceControllerName(renamed.getName());
                    binding.setSourceLabel(renamed.getName());
                }
            }
        }
        highlightedSourceKey = null;
        getModel().setDirty(true);
        sourceTable.refresh();
        targetTable.refresh();
        previewCurrentDraft();
    }

    private Optional<SourceRef> parseDraggedSource(Dragboard dragboard) {
        if (dragboard == null || !dragboard.hasString()) {
            return Optional.empty();
        }
        String content = dragboard.getString();
        if (content == null || !content.startsWith(DRAG_PREFIX)) {
            return Optional.empty();
        }
        String payload = content.substring(DRAG_PREFIX.length());
        int deviceSeparator = payload.indexOf(DRAG_SEPARATOR);
        if (deviceSeparator < 0) {
            return Optional.empty();
        }
        int typeSeparator = payload.indexOf(DRAG_SEPARATOR, deviceSeparator + 1);
        if (typeSeparator < 0) {
            return Optional.empty();
        }
        String deviceName = payload.substring(0, deviceSeparator);
        String typeName = payload.substring(deviceSeparator + 1, typeSeparator);
        String identity = payload.substring(typeSeparator + 1);
        try {
            ControllerValueType type = ControllerValueType.valueOf(typeName);
            return Optional.of(new SourceRef(deviceName, new ControllerKey(type, identity)));
        } catch (IllegalArgumentException e) {
            return Optional.empty();
        }
    }

    private static String parameterKey(String deviceName, MidiDeviceController controller) {
        ControllerKey key = controller.getKey();
        return deviceName + DRAG_SEPARATOR + key.type()
                .name() + DRAG_SEPARATOR + key.identity();
    }

    private static String rootCauseMessage(Throwable error) {
        Throwable cause = error;
        while (cause.getCause() != null) {
            cause = cause.getCause();
        }
        return Optional.ofNullable(cause.getMessage())
                .orElseGet(cause::toString);
    }

    private final class TargetBindingsCell extends TableCell<ModulationTargetViewModel, String> {
        private final FlowPane bindingsPane = new FlowPane(Orientation.HORIZONTAL, 4, 4);

        TargetBindingsCell() {
            bindingsPane.setAlignment(Pos.CENTER_RIGHT);
            bindingsPane.setMinWidth(0);
            bindingsPane.setMaxWidth(Double.MAX_VALUE);
            bindingsPane.prefWrapLengthProperty()
                    .bind(Bindings.createDoubleBinding(
                            () -> Math.max(80, getWidth() - 12), widthProperty()));
            setContentDisplay(ContentDisplay.GRAPHIC_ONLY);
            setMaxWidth(Double.MAX_VALUE);
        }

        @Override
        protected void updateItem(String item, boolean empty) {
            super.updateItem(item, empty);
            ModulationTargetViewModel target = empty ? null : getTableRow() == null ? null : getTableRow().getItem();
            if (target == null) {
                setGraphic(null);
                return;
            }
            bindingsPane.getChildren()
                    .clear();
            for (ModulationBindingViewModel binding : target.getBindings()) {
                bindingsPane.getChildren()
                        .add(createBindingChip(target, binding));
            }
            setGraphic(bindingsPane);
        }

        private HBox createBindingChip(ModulationTargetViewModel target, ModulationBindingViewModel binding) {
            HBox chip = new HBox();
            chip.getStyleClass()
                    .add("bindingChip");
            chip.setAlignment(Pos.CENTER_LEFT);
            Label label = new Label(binding.getSourceLabel());
            label.getStyleClass()
                    .add("bindingChipLabel");
            IconButton removeButton = new IconButton();
            removeButton.setIconClass("button-icon,icon-cancel");
            removeButton.setTooltipText("Remove binding");
            removeButton.getStyleClass()
                    .add("bindingChipRemove");
            removeButton.setFocusTraversable(false);
            removeButton.setOnAction(event -> {
                event.consume();
                onRemoveBinding(target, binding);
            });
            chip.getChildren()
                    .addAll(label, removeButton);
            if (highlightedSourceKey != null && binding.getSourceController() != null && highlightedSourceKey.equals(
                    parameterKey(binding.getSourceDeviceName(), binding.getSourceController()))) {
                chip.pseudoClassStateChanged(PSEUDO_HIGHLIGHTED, true);
            }
            return chip;
        }
    }

    private record SourceRef(String deviceName, ControllerKey controllerKey) {
    }
}
