package com.hypercube.mpm.javafx.widgets.dialog.modulation;

import com.hypercube.mpm.app.ModulationMatrixService;
import com.hypercube.mpm.javafx.JavaFxTestSupport;
import com.hypercube.mpm.javafx.widgets.button.IconButtonController;
import com.hypercube.mpm.javafx.widgets.dialog.MpmDialogLayoutController;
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
            assertEquals(2, controller.sourceTable.getItems()
                    .size());
            assertEquals(2, controller.targetTable.getItems()
                    .size());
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
            assertEquals("DAW Modulation Matrix", controller.getDialogStage()
                    .getTitle());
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
