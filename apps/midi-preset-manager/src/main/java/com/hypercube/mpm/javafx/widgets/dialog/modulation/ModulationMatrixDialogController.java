package com.hypercube.mpm.javafx.widgets.dialog.modulation;

import com.hypercube.mpm.app.ModulationMatrixService;
import com.hypercube.mpm.javafx.widgets.button.IconButton;
import com.hypercube.mpm.javafx.widgets.dialog.generic.GenericDialogController;
import com.hypercube.mpm.midi.ModulationBinding;
import com.hypercube.mpm.midi.ModulationMatrixDraft;
import com.hypercube.mpm.midi.ModulationParameter;
import com.hypercube.util.javafx.controller.DialogController;
import com.hypercube.util.javafx.controller.JavaFXSpringController;
import com.hypercube.util.javafx.model.ModelHelper;
import com.hypercube.util.javafx.view.properties.PropertiesHelper;
import javafx.beans.binding.Bindings;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.css.PseudoClass;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.geometry.Orientation;
import javafx.geometry.Pos;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ContentDisplay;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.Tooltip;
import javafx.scene.input.ClipboardContent;
import javafx.scene.input.Dragboard;
import javafx.scene.input.TransferMode;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Slf4j
@JavaFXSpringController
public class ModulationMatrixDialogController extends DialogController<ModulationMatrixDialog, ModulationMatrixViewModel> {
    private static final String DRAG_PREFIX = "mpm-modulation-source:";
    private static final String DRAG_SEPARATOR = "\u0000";
    private static final PseudoClass PSEUDO_DROP_TARGET = PseudoClass.getPseudoClass("drop-target");
    private static final PseudoClass PSEUDO_HIGHLIGHTED = PseudoClass.getPseudoClass("highlighted");

    @FXML
    ListView<ModulationParameterViewModel> sourceList;
    @FXML
    ListView<ModulationTargetViewModel> targetList;
    @FXML
    IconButton saveButton;
    @FXML
    CheckBox onlySelectedSourceCheckBox;
    @Autowired
    ModulationMatrixService modulationMatrixService;

    private String highlightedSourceKey;
    private ModulationParameterViewModel selectedSource;
    private FilteredList<ModulationTargetViewModel> filteredTargets;

    @Override
    public void onViewLoaded() {
        super.onViewLoaded();
        setModel(ModelHelper.forgeMMVM(new ModulationMatrixViewModel()));
        loadModel();
        sourceList.setItems(sourceItems());
        filteredTargets = new FilteredList<>(targetItems(), this::matchesTargetFilter);
        targetList.setItems(filteredTargets);
        targetList.setPlaceholder(new Label("No binding for the selected source"));
        sourceList.setCellFactory(list -> new SourceRowCell());
        targetList.setCellFactory(list -> new TargetRowCell());
        PropertiesHelper.onChange(onlySelectedSourceCheckBox, (oldValue, newValue) -> {
            getModel().setFilterBySelectedSource(Boolean.TRUE.equals(newValue));
            applyFilter();
        });
        PropertiesHelper.onChange(sourceList.getSelectionModel()
                .selectedItemProperty(), (oldValue, newValue) -> onSourceSelected(newValue));
        sourceList.setOnDragDetected(event -> {
            if (isFilterActive()) {
                return;
            }
            ModulationParameterViewModel source = sourceList.getSelectionModel()
                    .getSelectedItem();
            if (source == null) {
                return;
            }
            Dragboard dragboard = sourceList.startDragAndDrop(TransferMode.COPY);
            ClipboardContent content = new ClipboardContent();
            content.putString(DRAG_PREFIX + source.getDeviceName() + DRAG_SEPARATOR + source.getControllerName());
            dragboard.setContent(content);
            event.consume();
        });
    }

    @FXML
    public void onSave(ActionEvent event) {
        try {
            modulationMatrixService.save(buildDraftFromModel());
            close();
        } catch (RuntimeException e) {
            log.error("Unable to save modulation matrix", e);
            GenericDialogController.error("Unable to save modulation matrix", rootCauseMessage(e));
        }
    }

    @FXML
    public void onCancel(ActionEvent event) {
        close();
    }

    @SuppressWarnings("unchecked")
    private ObservableList<ModulationParameterViewModel> sourceItems() {
        return (ObservableList<ModulationParameterViewModel>) (List<?>) getModel().getSourceParameters();
    }

    @SuppressWarnings("unchecked")
    private ObservableList<ModulationTargetViewModel> targetItems() {
        return (ObservableList<ModulationTargetViewModel>) (List<?>) getModel().getTargets();
    }

    private void loadModel() {
        try {
            populateModel(modulationMatrixService.loadDraft());
        } catch (RuntimeException e) {
            log.error("Unable to load modulation matrix", e);
            getModel().setSummary("Unable to load modulation matrix: " + rootCauseMessage(e));
            getModel().setSavable(false);
            saveButton.setDisable(true);
        }
    }

    private void populateModel(ModulationMatrixDraft draft) {
        Map<String, ModulationTargetViewModel> targetsByKey = new LinkedHashMap<>();
        List<ModulationTargetViewModel> targets = new ArrayList<>();
        for (ModulationParameter targetParameter : draft.targetParameters()) {
            ModulationTargetViewModel target = new ModulationTargetViewModel();
            target.setDeviceName(targetParameter.deviceName());
            target.setControllerName(targetParameter.controller()
                    .getName());
            target.setLabel(targetParameter.label());
            target.setDetail(targetParameter.detail());
            target.setController(targetParameter.controller());
            targets.add(target);
            targetsByKey.put(parameterKey(targetParameter.deviceName(), targetParameter.controller()
                    .getName()), target);
        }
        for (ModulationBinding binding : draft.bindings()) {
            String targetKey = parameterKey(binding.target()
                    .deviceName(), binding.target()
                    .controller()
                    .getName());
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
        viewModel.setLabel(parameter.label());
        viewModel.setDetail(parameter.detail());
        viewModel.setController(parameter.controller());
        return viewModel;
    }

    private ModulationBindingViewModel toBindingViewModel(ModulationParameter source) {
        ModulationBindingViewModel viewModel = new ModulationBindingViewModel();
        viewModel.setSourceDeviceName(source.deviceName());
        viewModel.setSourceControllerName(source.controller()
                .getName());
        viewModel.setSourceLabel(source.label());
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
                bindings);
    }

    private void onSourceSelected(ModulationParameterViewModel selected) {
        selectedSource = selected;
        if (selected == null || getModel() == null) {
            applyFilter();
            return;
        }
        highlightedSourceKey = parameterKey(selected.getDeviceName(), selected.getControllerName());
        applyFilter();
        scrollToTargetForSource(selected);
    }

    private void scrollToTargetForSource(ModulationParameterViewModel source) {
        if (source == null || getModel() == null) {
            return;
        }
        Optional<ModulationTargetViewModel> target = getModel().findTargetForSource(source);
        target.ifPresent(value -> {
            int index = targetList.getItems()
                    .indexOf(value);
            if (index >= 0) {
                targetList.getSelectionModel()
                        .select(index);
                targetList.scrollTo(index);
            }
        });
    }

    private boolean isFilterActive() {
        return getModel() != null && getModel().isFilterBySelectedSource();
    }

    private boolean matchesTargetFilter(ModulationTargetViewModel target) {
        if (!isFilterActive()) {
            return true;
        }
        if (selectedSource == null) {
            return false;
        }
        return target.findBindingFrom(selectedSource.getDeviceName(), selectedSource.getControllerName())
                .isPresent();
    }

    private void applyFilter() {
        if (filteredTargets == null) {
            return;
        }
        filteredTargets.setPredicate(this::matchesTargetFilter);
        targetList.refresh();
    }

    private boolean onBindingDropped(ModulationTargetViewModel target, String sourceDevice, String sourceController) {
        if (target == null) {
            return false;
        }
        ModulationParameterViewModel source = getModel().getSourceParameters()
                .stream()
                .filter(parameter -> sourceDevice.equals(parameter.getDeviceName())
                        && sourceController.equals(parameter.getControllerName()))
                .findFirst()
                .orElse(null);
        if (source == null) {
            return false;
        }
        getModel().addBinding(target, toBindingViewModel(source));
        sourceList.refresh();
        applyFilter();
        targetList.refresh();
        int index = targetList.getItems()
                .indexOf(target);
        if (index >= 0) {
            targetList.getSelectionModel()
                    .select(index);
            targetList.scrollTo(index);
        }
        return true;
    }

    private void onRemoveBinding(ModulationTargetViewModel target, ModulationBindingViewModel binding) {
        if (target.getBindings()
                .remove(binding)) {
            getModel().setDirty(true);
            sourceList.refresh();
            applyFilter();
            targetList.refresh();
        }
    }

    private boolean hasBindingForSource(ModulationParameterViewModel source) {
        if (source == null || getModel() == null) {
            return false;
        }
        return getModel().getTargets()
                .stream()
                .anyMatch(target -> target.findBindingFrom(source.getDeviceName(), source.getControllerName())
                        .isPresent());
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
        int separator = payload.indexOf(DRAG_SEPARATOR);
        if (separator < 0) {
            return Optional.empty();
        }
        return Optional.of(new SourceRef(payload.substring(0, separator), payload.substring(separator + 1)));
    }

    private static String parameterKey(String deviceName, String controllerName) {
        return deviceName + DRAG_SEPARATOR + controllerName;
    }

    private static String rootCauseMessage(Throwable error) {
        Throwable cause = error;
        while (cause.getCause() != null) {
            cause = cause.getCause();
        }
        return Optional.ofNullable(cause.getMessage())
                .orElseGet(cause::toString);
    }

    private final class SourceRowCell extends ListCell<ModulationParameterViewModel> {
        private final Label label = new Label();
        private final Region indicator = new Region();
        private final HBox row = new HBox();

        SourceRowCell() {
            label.getStyleClass()
                    .add("sourceRowLabel");
            indicator.getStyleClass()
                    .add("sourceBindingIndicator");
            Region spacer = new Region();
            HBox.setHgrow(spacer, Priority.ALWAYS);
            row.setAlignment(Pos.CENTER_LEFT);
            row.getChildren()
                    .addAll(label, spacer, indicator);
            row.prefWidthProperty()
                    .bind(widthProperty()
                            .subtract(18));
            setContentDisplay(ContentDisplay.GRAPHIC_ONLY);
        }

        @Override
        protected void updateItem(ModulationParameterViewModel item, boolean empty) {
            super.updateItem(item, empty);
            if (empty || item == null) {
                setGraphic(null);
                setTooltip(null);
                return;
            }
            label.setText(item.getLabel());
            setTooltip(new Tooltip(item.getDetail()));
            boolean bound = hasBindingForSource(item);
            indicator.setVisible(bound);
            indicator.setManaged(bound);
            setGraphic(row);
        }
    }

    private final class TargetRowCell extends ListCell<ModulationTargetViewModel> {
        private final HBox row = new HBox();
        private final Label targetLabel = new Label();
        private final FlowPane bindingsPane = new FlowPane(Orientation.HORIZONTAL, 4, 4);

        TargetRowCell() {
            row.getStyleClass()
                    .add("targetRow");
            row.setAlignment(Pos.CENTER_LEFT);
            row.setSpacing(8);
            row.prefWidthProperty()
                    .bind(widthProperty()
                            .subtract(18));
            targetLabel.getStyleClass()
                    .add("targetLabel");
            targetLabel.setMinWidth(180);
            targetLabel.setPrefWidth(180);
            targetLabel.setMaxWidth(180);
            targetLabel.setWrapText(true);
            HBox.setHgrow(bindingsPane, Priority.ALWAYS);
            bindingsPane.setAlignment(Pos.TOP_RIGHT);
            bindingsPane.setMinWidth(0);
            bindingsPane.setMaxWidth(Double.MAX_VALUE);
            bindingsPane.prefWrapLengthProperty()
                    .bind(Bindings.createDoubleBinding(
                            () -> Math.max(120, getWidth() - 222), widthProperty()));
            row.getChildren()
                    .addAll(targetLabel, bindingsPane);
            setContentDisplay(ContentDisplay.GRAPHIC_ONLY);
            setMaxWidth(Double.MAX_VALUE);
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
                        && onBindingDropped(getItem(), dragged.get()
                        .deviceName(), dragged.get()
                        .controllerName());
                event.setDropCompleted(success);
                pseudoClassStateChanged(PSEUDO_DROP_TARGET, false);
                event.consume();
            });
        }

        @Override
        protected void updateItem(ModulationTargetViewModel item, boolean empty) {
            super.updateItem(item, empty);
            if (empty || item == null) {
                setGraphic(null);
                return;
            }
            targetLabel.setText(item.getLabel());
            targetLabel.setTooltip(new Tooltip(item.getDetail()));
            bindingsPane.getChildren()
                    .clear();
            for (ModulationBindingViewModel binding : item.getBindings()) {
                if (isFilterActive() && selectedSource != null
                        && !binding.matchesSource(selectedSource.getDeviceName(), selectedSource.getControllerName())) {
                    continue;
                }
                bindingsPane.getChildren()
                        .add(createBindingChip(item, binding));
            }
            setGraphic(row);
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
            if (highlightedSourceKey != null && highlightedSourceKey.equals(
                    parameterKey(binding.getSourceDeviceName(), binding.getSourceControllerName()))) {
                chip.pseudoClassStateChanged(PSEUDO_HIGHLIGHTED, true);
            }
            return chip;
        }
    }

    private record SourceRef(String deviceName, String controllerName) {
    }
}
