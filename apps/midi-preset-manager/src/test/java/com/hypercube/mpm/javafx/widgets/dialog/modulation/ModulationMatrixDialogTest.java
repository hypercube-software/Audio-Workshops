package com.hypercube.mpm.javafx.widgets.dialog.modulation;

import com.hypercube.mpm.app.ModulationMatrixService;
import com.hypercube.mpm.javafx.JavaFxTestSupport;
import com.hypercube.mpm.javafx.widgets.button.IconButtonController;
import com.hypercube.mpm.javafx.widgets.dialog.MpmDialogLayoutController;
import com.hypercube.mpm.javafx.widgets.filter.FilterTextInputController;
import com.hypercube.mpm.midi.MidiRouter;
import com.hypercube.mpm.midi.ModulationBinding;
import com.hypercube.mpm.midi.ModulationMatrixDraft;
import com.hypercube.mpm.midi.ModulationMatrixKind;
import com.hypercube.mpm.midi.ModulationParameter;
import com.hypercube.util.javafx.controller.ControllerHelper;
import com.hypercube.util.javafx.controller.DialogController;
import com.hypercube.util.javafx.controller.DialogIcon;
import com.hypercube.workshop.midiworkshop.api.sysex.library.device.ControllerValueType;
import com.hypercube.workshop.midiworkshop.api.sysex.library.device.MidiDeviceController;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.context.ConfigurableApplicationContext;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ModulationMatrixDialogTest {

    @BeforeAll
    static void startJavaFX() throws Exception {
        JavaFxTestSupport.startToolkit();
    }

    @Test
    void populatesTheModelFiltersTargetsAndSavesTheEditedDraft() throws Exception {
        ModulationParameter sourceModulation = parameter("MPK-261", "Modulation", "01");
        ModulationParameter sourceExpression = parameter("MPK-261", "Expression", "0B");
        ModulationParameter targetFm = parameter("Micron", "FM 1", "0009");
        ModulationParameter targetAttack = parameter("Micron", "VCA Attack", "0042");
        ModulationMatrixDraft draft = new ModulationMatrixDraft(
                List.of(sourceModulation, sourceExpression),
                List.of(targetFm, targetAttack),
                List.of(new ModulationBinding(sourceModulation, targetFm)));

        ModulationMatrixService service = mock(ModulationMatrixService.class);
        when(service.loadDraft(ModulationMatrixKind.INPUTS)).thenReturn(draft);

        runDialog(service, controller -> {
            var model = controller.getModel();
            assertEquals("2 source parameters, 2 target parameters", model.getSummary());
            assertEquals("Source: MPK-261", controller.sourceTitle.getText());
            assertEquals(2, controller.sourceTable.getItems()
                    .size());
            assertEquals("Modulation", controller.sourceTable.getItems()
                    .get(0)
                    .getLabel());
            assertEquals("Expression", controller.sourceTable.getItems()
                    .get(1)
                    .getLabel());
            assertEquals(2, controller.targetTable.getItems()
                    .size());
            assertEquals("FM 1", controller.targetTable.getItems()
                    .get(0)
                    .getLabel());
            assertEquals("VCA Attack", controller.targetTable.getItems()
                    .get(1)
                    .getLabel());
            assertFalse(controller.saveButton.isDisabled());

            controller.sourceTable.getSelectionModel()
                    .select(1);
            assertEquals(2, controller.targetTable.getItems()
                    .size());
            controller.sourceTable.getSelectionModel()
                    .select(0);
            assertEquals(2, controller.targetTable.getItems()
                    .size());

            controller.onSave(null);
            ArgumentCaptor<ModulationMatrixDraft> savedDraft = ArgumentCaptor.forClass(ModulationMatrixDraft.class);
            verify(service).save(savedDraft.capture());
            assertEquals(2, savedDraft.getValue()
                    .sourceParameters()
                    .size());
            assertEquals(2, savedDraft.getValue()
                    .targetParameters()
                    .size());
            assertEquals(ModulationMatrixKind.INPUTS, savedDraft.getValue()
                    .kind());
            assertEquals(List.of(new ModulationBinding(sourceModulation, targetFm)), savedDraft.getValue()
                    .bindings());
        });
    }

    @Test
    void filtersTargetParametersByLabelWithoutDroppingThemFromTheSavedDraft() throws Exception {
        ModulationParameter sourceModulation = parameter("MPK-261", "Modulation", "01");
        ModulationParameter targetFm = parameter("Micron", "FM 1", "0009");
        ModulationParameter targetAttack = parameter("Micron", "VCA Attack", "0042");
        ModulationParameter targetCutoff = parameter("Micron", "Filter Cutoff", "0043");
        ModulationMatrixDraft draft = new ModulationMatrixDraft(
                List.of(sourceModulation),
                List.of(targetFm, targetAttack, targetCutoff),
                List.of(new ModulationBinding(sourceModulation, targetAttack)));

        ModulationMatrixService service = mock(ModulationMatrixService.class);
        when(service.loadDraft(ModulationMatrixKind.INPUTS)).thenReturn(draft);

        runDialog(service, controller -> {
            assertEquals(3, controller.targetTable.getItems()
                    .size());

            controller.targetFilter.setText("attack");
            assertEquals(1, controller.targetTable.getItems()
                    .size());
            assertEquals("VCA Attack", controller.targetTable.getItems()
                    .getFirst()
                    .getLabel());

            // Selecting a source whose bound target is hidden by the filter must not fail.
            controller.sourceTable.getSelectionModel()
                    .select(0);

            controller.targetFilter.setText("filter");
            assertEquals(1, controller.targetTable.getItems()
                    .size());
            assertEquals("Filter Cutoff", controller.targetTable.getItems()
                    .getFirst()
                    .getLabel());

            controller.targetFilter.setText("");
            assertEquals(3, controller.targetTable.getItems()
                    .size());

            controller.targetFilter.setText("unknown");
            assertTrue(controller.targetTable.getItems()
                    .isEmpty());

            controller.onSave(null);
            ArgumentCaptor<ModulationMatrixDraft> savedDraft = ArgumentCaptor.forClass(ModulationMatrixDraft.class);
            verify(service).save(savedDraft.capture());
            assertEquals(3, savedDraft.getValue()
                    .targetParameters()
                    .size());
        });
    }

    @Test
    void configuringTheDawMatrixReloadsTheDawDraft() throws Exception {
        ModulationParameter dawModulation = parameter("DAW", "Modulation", "01");
        ModulationParameter targetFm = parameter("Micron", "FM 1", "0009");
        ModulationMatrixDraft draft = new ModulationMatrixDraft(
                List.of(dawModulation),
                List.of(targetFm),
                List.of(new ModulationBinding(dawModulation, targetFm)),
                java.util.Set.of("DAW"),
                java.util.Set.of("Micron"),
                java.util.Map.of(),
                ModulationMatrixKind.DAW);
        ModulationMatrixService service = mock(ModulationMatrixService.class);
        when(service.loadDraft(ModulationMatrixKind.INPUTS)).thenReturn(draft);
        when(service.loadDraft(ModulationMatrixKind.DAW)).thenReturn(draft);

        runDialog(service, controller -> {
            controller.configure(ModulationMatrixKind.DAW);
            assertEquals("DAW modulation matrix", controller.getDialogStage()
                    .getTitle());
            assertEquals("Source: DAW", controller.sourceTitle.getText());
            assertEquals(1, controller.sourceTable.getItems()
                    .size());
            assertEquals("DAW", controller.sourceTable.getItems()
                    .getFirst()
                    .getDeviceName());
            controller.onSave(null);
            ArgumentCaptor<ModulationMatrixDraft> savedDraft = ArgumentCaptor.forClass(ModulationMatrixDraft.class);
            verify(service).save(savedDraft.capture());
            assertEquals(ModulationMatrixKind.DAW, savedDraft.getValue()
                    .kind());
        });
    }

    @Test
    void usesTargetDeviceNameInTitleAndSendsEditedCurrentValues() throws Exception {
        ModulationParameter sourceModulation = parameter("MPK-261", "Modulation", "01");
        ModulationParameter targetFm = new ModulationParameter("Micron",
                new MidiDeviceController(ControllerValueType.NRPN_MSB_LSB, "FM 1", "0009", 0, 1000));
        ModulationMatrixDraft draft = new ModulationMatrixDraft(
                List.of(sourceModulation),
                List.of(targetFm),
                List.of(),
                java.util.Set.of("MPK-261"),
                java.util.Set.of("Micron"),
                java.util.Map.of(),
                ModulationMatrixKind.INPUTS);
        ModulationMatrixService service = mock(ModulationMatrixService.class);
        when(service.loadDraft(ModulationMatrixKind.INPUTS)).thenReturn(draft);
        MidiRouter midiRouter = mock(MidiRouter.class);

        runDialog(service, controller -> {
            controller.midiRouter = midiRouter;
            controller.configure(ModulationMatrixKind.INPUTS);
            assertEquals("Micron modulation matrix", controller.getDialogStage()
                    .getTitle());
            var target = controller.targetTable.getItems()
                    .getFirst();
            controller.sendTargetValue(target, 500);
            verify(midiRouter).sendControllerValueToMainDestination(target.getController(), 500);
            assertEquals("500", target.getCurrentValue());

            controller.sendTargetValue(target, 5000);
            verify(midiRouter).sendControllerValueToMainDestination(target.getController(), 1000);
            assertEquals("1000", target.getCurrentValue());
        });
    }

    @Test
    void keepsTheSameSourceBoundToSeveralTargets() throws Exception {
        ModulationParameter sourceModulation = parameter("MPK-261", "Modulation", "01");
        ModulationParameter targetFm = parameter("Micron", "FM 1", "0009");
        ModulationParameter targetAttack = parameter("Micron", "VCA Attack", "0042");
        ModulationMatrixDraft draft = new ModulationMatrixDraft(
                List.of(sourceModulation),
                List.of(targetFm, targetAttack),
                List.of(new ModulationBinding(sourceModulation, targetFm)));
        ModulationMatrixService service = mock(ModulationMatrixService.class);
        when(service.loadDraft(ModulationMatrixKind.INPUTS)).thenReturn(draft);

        runDialog(service, controller -> {
            var source = controller.sourceTable.getItems()
                    .getFirst();
            var secondTarget = controller.targetTable.getItems()
                    .stream()
                    .filter(target -> "VCA Attack".equals(target.getLabel()))
                    .findFirst()
                    .orElseThrow();
            ModulationBindingViewModel binding = new ModulationBindingViewModel();
            binding.setSourceDeviceName(source.getDeviceName());
            binding.setSourceControllerName(source.getControllerName());
            binding.setSourceLabel(source.getLabel());
            binding.setSourceController(source.getController());
            controller.getModel()
                    .addBinding(secondTarget, binding);
            // Adding the same source to the same target again is a no-op.
            controller.getModel()
                    .addBinding(secondTarget, binding);

            controller.onSave(null);
            ArgumentCaptor<ModulationMatrixDraft> savedDraft = ArgumentCaptor.forClass(ModulationMatrixDraft.class);
            verify(service).save(savedDraft.capture());
            assertEquals(2, savedDraft.getValue()
                    .bindings()
                    .size());
        });
    }

    @Test
    void mapsVerticalMouseDragToTheTargetValueRange() {
        assertTrue(ModulationMatrixDialogController.valueFromDrag(64, 100, 0, 0, 127) > 64);
        assertTrue(ModulationMatrixDialogController.valueFromDrag(64, 100, 200, 0, 127) < 64);
        assertEquals(0, ModulationMatrixDialogController.valueFromDrag(10, 100, 10_000, 0, 127));
        assertEquals(127, ModulationMatrixDialogController.valueFromDrag(120, 100, -10_000, 0, 127));
    }

    @Test
    void rightButtonDragUsesAFinerResolution() {
        // 50 pixels sweep about 25 units on the normal 0..127 mapping, but only 2 units in fine mode.
        assertEquals(89, ModulationMatrixDialogController.valueFromDrag(64, 100, 50, 0, 127));
        assertEquals(66, ModulationMatrixDialogController.valueFromDrag(64, 100, 50, 0, 127, true));
        assertEquals(64, ModulationMatrixDialogController.valueFromDrag(64, 100, 90, 0, 127, true));
        assertEquals(65, ModulationMatrixDialogController.valueFromDrag(64, 100, 89, 0, 127, true));
        assertEquals(127, ModulationMatrixDialogController.valueFromDrag(120, 100, -10_000, 0, 127, true));
        assertEquals(0, ModulationMatrixDialogController.valueFromDrag(10, 100, 10_000, 0, 127, true));
    }

    @Test
    void keepsDuplicateTargetNamesDistinctByType() throws Exception {
        ModulationParameter sourceModulation = parameter("MPK-261", "Modulation", "01");
        MidiDeviceController ccCutoff = new MidiDeviceController(ControllerValueType.CC, "Filter Cutoff", "4A", 0, 127);
        MidiDeviceController sysexCutoff = new MidiDeviceController(ControllerValueType.SYSEX,
                "Filter Cutoff", "NormalVoiceParam($01,$0B,$00,lsb)", 0, 127);
        ModulationParameter targetCc = new ModulationParameter("Micron", ccCutoff);
        ModulationParameter targetSysex = new ModulationParameter("Micron", sysexCutoff);
        ModulationMatrixDraft draft = new ModulationMatrixDraft(
                List.of(sourceModulation),
                List.of(targetCc, targetSysex),
                List.of(new ModulationBinding(sourceModulation, targetSysex)));

        ModulationMatrixService service = mock(ModulationMatrixService.class);
        when(service.loadDraft(ModulationMatrixKind.INPUTS)).thenReturn(draft);

        runDialog(service, controller -> {
            var rows = controller.targetTable.getItems();
            assertEquals(2, rows.size());
            var sysexRow = rows.stream()
                    .filter(row -> row.getController()
                            .getType() == ControllerValueType.SYSEX)
                    .findFirst()
                    .orElseThrow();
            var ccRow = rows.stream()
                    .filter(row -> row.getController()
                            .getType() == ControllerValueType.CC)
                    .findFirst()
                    .orElseThrow();
            assertEquals(1, sysexRow.getBindings()
                    .size());
            assertEquals(0, ccRow.getBindings()
                    .size());
        });
    }

    @Test
    void loadFailuresShowTheErrorAndDisableSave() throws Exception {
        ModulationMatrixService service = mock(ModulationMatrixService.class);
        when(service.loadDraft(ModulationMatrixKind.INPUTS)).thenThrow(new IllegalStateException("boom"));

        runDialog(service, controller -> {
            assertEquals("Unable to load modulation matrix: boom", controller.getModel()
                    .getSummary());
            assertTrue(controller.saveButton.isDisabled());
        });
    }

    private static void runDialog(ModulationMatrixService service,
                                  ThrowingConsumer<ModulationMatrixDialogController> assertions) throws Exception {
        ConfigurableApplicationContext springContext = mock(ConfigurableApplicationContext.class);
        ModulationMatrixDialogController dialogController = new ModulationMatrixDialogController();
        dialogController.modulationMatrixService = service;
        when(springContext.getBean(ModulationMatrixDialogController.class)).thenReturn(dialogController);
        when(springContext.getBean(MpmDialogLayoutController.class)).thenAnswer(invocation -> new MpmDialogLayoutController());
        when(springContext.getBean(IconButtonController.class)).thenAnswer(invocation -> new IconButtonController());
        when(springContext.getBean(FilterTextInputController.class)).thenAnswer(invocation -> new FilterTextInputController());

        boolean previousLaunchMode = ControllerHelper.isNonSceneBuilderLaunch();
        ConfigurableApplicationContext previousContext = ControllerHelper.getSpringContext();
        JavaFxTestSupport.runOnFxThread(() -> {
            ControllerHelper.setNonSceneBuilderLaunch(true);
            ControllerHelper.setSpringContext(springContext);
            try {
                ModulationMatrixDialogController controller = DialogController.buildDialog(
                        ModulationMatrixDialog.class, null, DialogIcon.NONE, false);
                assertSame(dialogController, controller);
                assertions.accept(controller);
            } finally {
                ControllerHelper.setSpringContext(previousContext);
                ControllerHelper.setNonSceneBuilderLaunch(previousLaunchMode);
            }
        });
    }

    private static ModulationParameter parameter(String deviceName, String controllerName, String identity) {
        ControllerValueType type = identity.length() == 4
                ? ControllerValueType.NRPN_MSB_LSB
                : ControllerValueType.CC;
        return new ModulationParameter(deviceName,
                new MidiDeviceController(type, controllerName, identity, 0, 127));
    }

    @FunctionalInterface
    private interface ThrowingConsumer<T> {
        void accept(T value) throws Exception;
    }
}
