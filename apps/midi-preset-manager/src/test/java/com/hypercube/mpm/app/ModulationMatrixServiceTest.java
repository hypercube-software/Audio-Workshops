package com.hypercube.mpm.app;

import com.hypercube.mpm.config.ConfigurationService;
import com.hypercube.mpm.config.ModulationMatrix;
import com.hypercube.mpm.config.MpmDataFolder;
import com.hypercube.mpm.config.MpmFolders;
import com.hypercube.mpm.config.MpmSettingsService;
import com.hypercube.mpm.config.ProjectConfiguration;
import com.hypercube.mpm.midi.MidiRouter;
import com.hypercube.mpm.midi.ModulationBinding;
import com.hypercube.mpm.midi.ModulationMatrixDraft;
import com.hypercube.mpm.midi.ModulationMatrixResolver;
import com.hypercube.mpm.midi.ModulationParameter;
import com.hypercube.workshop.midiworkshop.api.MidiPortsManager;
import com.hypercube.workshop.midiworkshop.api.errors.MidiConfigError;
import com.hypercube.workshop.midiworkshop.api.ports.local.in.MidiInPort;
import com.hypercube.workshop.midiworkshop.api.sysex.library.MidiDeviceLibrary;
import com.hypercube.workshop.midiworkshop.api.sysex.library.device.ControllerValueType;
import com.hypercube.workshop.midiworkshop.api.sysex.library.device.MidiDeviceController;
import com.hypercube.workshop.midiworkshop.api.sysex.library.device.MidiDeviceDefinition;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ModulationMatrixServiceTest {
    @Mock
    ConfigurationService configurationService;
    @Mock
    MidiRouter midiRouter;
    @Mock
    MidiDeviceLibrary library;
    @TempDir
    Path tempDir;

    ProjectConfiguration configuration;
    MidiDeviceDefinition sourceDevice;
    MidiDeviceDefinition targetDevice;
    MpmSettingsService settingsService;
    ModulationMatrixService service;
    String previousDataFolder;

    @BeforeEach
    void setUp() {
        previousDataFolder = System.getProperty(MpmDataFolder.PROPERTY_DATA_FOLDER);
        System.setProperty(MpmDataFolder.PROPERTY_DATA_FOLDER, tempDir.toString());
        settingsService = spy(new MpmSettingsService());
        configuration = new ProjectConfiguration();
        sourceDevice = device("MPK-261",
                controller("Modulation", "01", 0, 127),
                controller("Expression", "0B", 0, 127));
        targetDevice = device("Micron",
                controller("FM 1", "0009", 0, 1000),
                controller("VCA Attack", "0042", 0, 255));
        org.mockito.Mockito.lenient().when(library.getDevice("MPK-261")).thenReturn(java.util.Optional.of(sourceDevice));
        org.mockito.Mockito.lenient().when(library.getDevice("Micron")).thenReturn(java.util.Optional.of(targetDevice));
        configuration.setMidiDeviceLibrary(library);
        when(configurationService.getProjectConfiguration()).thenReturn(configuration);
        service = new ModulationMatrixService(configurationService, midiRouter, settingsService);
    }

    @AfterEach
    void tearDown() {
        if (previousDataFolder == null) {
            System.clearProperty(MpmDataFolder.PROPERTY_DATA_FOLDER);
        } else {
            System.setProperty(MpmDataFolder.PROPERTY_DATA_FOLDER, previousDataFolder);
        }
    }

    @Test
    void savePushesTheModelToTheConfigurationAndRefreshesMappers() {
        MidiDeviceController source = ModulationMatrixResolver.findControllerByName(
                sourceDevice,
                "Modulation");
        MidiDeviceController target = ModulationMatrixResolver.findControllerByName(targetDevice, "FM 1");
        ModulationMatrixDraft draft = new ModulationMatrixDraft(
                List.of(new ModulationParameter("MPK-261", source)),
                List.of(new ModulationParameter("Micron", target)),
                List.of(new ModulationBinding(
                        new ModulationParameter("MPK-261", source),
                        new ModulationParameter("Micron", target))));

        service.save(draft);

        assertTrue(Files.isRegularFile(MpmFolders.getSettingsFile()
                .toPath()));
        verify(midiRouter).refreshModulationMatrices();
        assertEquals(1, settingsService.getModulationMatrices()
                .size());
        ModulationMatrix matrix = settingsService.getModulationMatrices()
                .getFirst();
        assertEquals("MPK-261", matrix.getSourceDevice());
        assertEquals("Micron", matrix.getTargetDevice());
        assertEquals(Map.of("Modulation", "FM 1"), matrix.asMap());
    }

    @Test
    void saveDisambiguatesDuplicateTargetNamesByType() {
        MidiDeviceController ccCutoff = new MidiDeviceController(ControllerValueType.CC, "Filter Cutoff", "4A", 0, 127);
        MidiDeviceController sysexCutoff = new MidiDeviceController(ControllerValueType.SYSEX,
                "Filter Cutoff", "NormalVoiceParam($01,$0B,$00,lsb)", 0, 127);
        targetDevice.setControllers(List.of(ccCutoff, sysexCutoff));
        MidiDeviceController source = ModulationMatrixResolver.findControllerByName(sourceDevice, "Modulation");
        ModulationParameter sourceParameter = new ModulationParameter("MPK-261", source);
        ModulationParameter ccParameter = new ModulationParameter("Micron", ccCutoff);
        ModulationParameter sysexParameter = new ModulationParameter("Micron", sysexCutoff);
        ModulationMatrixDraft draft = new ModulationMatrixDraft(
                List.of(sourceParameter),
                List.of(ccParameter, sysexParameter),
                List.of(new ModulationBinding(sourceParameter, sysexParameter)));

        service.save(draft);

        assertEquals(1, settingsService.getModulationMatrices()
                .size());
        ModulationMatrix matrix = settingsService.getModulationMatrices()
                .getFirst();
        assertEquals(List.of(Map.of("Modulation", "Filter Cutoff [SYSEX]")),
                matrix.getMappings());
    }

    @Test
    void failedDiskSaveRestoresThePreviousMatrixAndSkipsRefresh() {
        ModulationMatrix previous = new ModulationMatrix("MPK-261", "Micron", List.of(Map.of("Modulation", "VCA Attack")));
        settingsService.setModulationMatrices(List.of(previous));
        doThrow(new RuntimeException("disk full")).when(settingsService)
                .save();
        MidiDeviceController source = ModulationMatrixResolver.findControllerByName(sourceDevice, "Modulation");
        MidiDeviceController target = ModulationMatrixResolver.findControllerByName(targetDevice, "FM 1");
        ModulationMatrixDraft draft = new ModulationMatrixDraft(
                List.of(new ModulationParameter("MPK-261", source)),
                List.of(new ModulationParameter("Micron", target)),
                List.of(new ModulationBinding(
                        new ModulationParameter("MPK-261", source),
                        new ModulationParameter("Micron", target))));

        assertThrows(RuntimeException.class, () -> service.save(draft));

        assertEquals(List.of(previous), settingsService.getModulationMatrices());
    }

    @Test
    void duplicateSourceBindingIsRejectedBeforeSaving() {
        MidiDeviceController source = ModulationMatrixResolver.findControllerByName(sourceDevice, "Modulation");
        MidiDeviceController target = ModulationMatrixResolver.findControllerByName(targetDevice, "FM 1");
        ModulationParameter sourceParameter = new ModulationParameter("MPK-261", source);
        ModulationParameter targetParameter = new ModulationParameter("Micron", target);
        ModulationMatrixDraft draft = new ModulationMatrixDraft(
                List.of(sourceParameter),
                List.of(targetParameter),
                List.of(new ModulationBinding(sourceParameter, targetParameter),
                        new ModulationBinding(sourceParameter, targetParameter)));

        assertThrows(MidiConfigError.class, () -> service.save(draft));
    }

    @Test
    void saveAllowsOneSourceToDriveSeveralTargets() {
        MidiDeviceController source = ModulationMatrixResolver.findControllerByName(sourceDevice, "Modulation");
        MidiDeviceController fm = ModulationMatrixResolver.findControllerByName(targetDevice, "FM 1");
        MidiDeviceController attack = ModulationMatrixResolver.findControllerByName(targetDevice, "VCA Attack");
        ModulationParameter sourceParameter = new ModulationParameter("MPK-261", source);
        ModulationParameter fmParameter = new ModulationParameter("Micron", fm);
        ModulationParameter attackParameter = new ModulationParameter("Micron", attack);
        ModulationMatrixDraft draft = new ModulationMatrixDraft(
                List.of(sourceParameter),
                List.of(fmParameter, attackParameter),
                List.of(new ModulationBinding(sourceParameter, fmParameter),
                        new ModulationBinding(sourceParameter, attackParameter)));

        service.save(draft);

        assertEquals(1, settingsService.getModulationMatrices()
                .size());
        ModulationMatrix matrix = settingsService.getModulationMatrices()
                .getFirst();
        assertEquals(List.of(Map.of("Modulation", "FM 1"), Map.of("Modulation", "VCA Attack")),
                matrix.getMappings());
    }

    @Test
    void previewKeepsOneSourceMappedToSeveralTargets() {
        sourceDevice.setInputMidiDevice("In MPK");
        targetDevice.setInputMidiDevice("In Micron");
        when(library.getDevice("MPK-261")).thenReturn(Optional.of(sourceDevice));
        when(library.getDevice("Micron")).thenReturn(Optional.of(targetDevice));
        when(library.getDevices()).thenReturn(Map.of("MPK-261", sourceDevice, "Micron", targetDevice));
        configuration.setSelectedInputs(List.of("MPK-261"));
        configuration.setSelectedOutput("Micron");
        MidiDeviceController source = ModulationMatrixResolver.findControllerByName(sourceDevice, "Modulation");
        MidiDeviceController fm = ModulationMatrixResolver.findControllerByName(targetDevice, "FM 1");
        MidiDeviceController attack = ModulationMatrixResolver.findControllerByName(targetDevice, "VCA Attack");
        ModulationParameter sourceParameter = new ModulationParameter("MPK-261", source);
        ModulationParameter fmParameter = new ModulationParameter("Micron", fm);
        ModulationParameter attackParameter = new ModulationParameter("Micron", attack);
        ModulationMatrixDraft draft = new ModulationMatrixDraft(
                List.of(sourceParameter),
                List.of(fmParameter, attackParameter),
                List.of(new ModulationBinding(sourceParameter, fmParameter),
                        new ModulationBinding(sourceParameter, attackParameter)),
                java.util.Set.of("MPK-261"), java.util.Set.of("Micron"), Map.of());

        service.preview(draft);

        ModulationMatrix matrix = settingsService.getModulationMatrices()
                .stream()
                .filter(candidate -> candidate.getSourceDevice()
                        .equals("MPK-261"))
                .findFirst()
                .orElseThrow();
        assertEquals(List.of(Map.of("Modulation", "FM 1"), Map.of("Modulation", "VCA Attack")),
                matrix.getMappings());
    }

    @Test
    void loadDraftUsesOnlySelectedInputsAndSelectedTargetAndExcludesSelfPairs() {
        sourceDevice.setInputMidiDevice("In MPK");
        targetDevice.setInputMidiDevice("In Micron");
        MidiDeviceDefinition emptyDevice = device("Empty");
        Map<String, MidiDeviceDefinition> devices = new LinkedHashMap<>();
        devices.put("MPK-261", sourceDevice);
        devices.put("Micron", targetDevice);
        devices.put("Empty", emptyDevice);
        when(library.getDevices()).thenReturn(devices);
        when(library.getDevice("MPK-261")).thenReturn(Optional.of(sourceDevice));
        when(library.getDevice("Micron")).thenReturn(Optional.of(targetDevice));
        configuration.setSelectedInputs(List.of("MPK-261", "Micron"));
        configuration.setSelectedOutput("Micron");
        settingsService.setModulationMatrices(List.of(
                new ModulationMatrix("MPK-261", "MPK-261", List.of(Map.of("Modulation", "Expression"))),
                new ModulationMatrix("MPK-261", "Micron", List.of(Map.of("Modulation", "FM 1"))),
                new ModulationMatrix("MPK-261", "Empty", List.of(Map.of("Modulation", "FM 1")))));

        ModulationMatrixDraft draft = service.loadDraft();

        assertEquals(java.util.Set.of("MPK-261", "Micron"), draft.sourceDevices());
        assertEquals(java.util.Set.of("Micron"), draft.targetDevices());
        assertFalse(draft.sourceDevices()
                .contains("Empty"));
        assertEquals(List.of(new ModulationBinding(
                        new ModulationParameter("MPK-261", sourceDevice.getControllers()
                                .getFirst()),
                        new ModulationParameter("Micron", targetDevice.getControllers()
                                .getFirst()))),
                draft.bindings());
        assertTrue(draft.bindings()
                .stream()
                .noneMatch(binding -> binding.source()
                        .deviceName()
                        .equals(binding.target()
                                .deviceName())));
    }

    @Test
    void dawDraftUsesOnlyDawAsSourceAndSelectedTarget() {
        targetDevice.setInputMidiDevice("In Micron");
        targetDevice.setDawMidiDevice("DAW In");
        MidiDeviceDefinition dawDevice = device("DAW", controller("Modulation", "01", 0, 127));
        when(library.getDevice("Micron")).thenReturn(Optional.of(targetDevice));
        when(library.getDevice("DAW")).thenReturn(Optional.of(dawDevice));
        when(library.getDevices()).thenReturn(Map.of("Micron", targetDevice, "DAW", dawDevice));
        configuration.setSelectedInputs(List.of("MPK-261"));
        configuration.setSelectedOutput("Micron");
        settingsService.setModulationMatrices(List.of(
                new ModulationMatrix("DAW", "Micron", List.of(Map.of("Modulation", "FM 1")))));

        ModulationMatrixDraft draft = service.loadDraft(com.hypercube.mpm.midi.ModulationMatrixKind.DAW);

        assertEquals(java.util.Set.of("DAW"), draft.sourceDevices());
        assertEquals(java.util.Set.of("Micron"), draft.targetDevices());
        assertEquals(com.hypercube.mpm.midi.ModulationMatrixKind.DAW, draft.kind());
        assertEquals(List.of(new ModulationParameter("DAW", dawDevice.getControllers()
                        .getFirst())),
                draft.sourceParameters());
        assertEquals(1, draft.bindings()
                .size());
    }

    @Test
    void savingAInputsMatrixPreservesMatricesOutsideTheDialogScope() {
        sourceDevice.setInputMidiDevice("In MPK");
        targetDevice.setInputMidiDevice("In Micron");
        when(library.getDevice("MPK-261")).thenReturn(Optional.of(sourceDevice));
        when(library.getDevice("Micron")).thenReturn(Optional.of(targetDevice));
        MidiDeviceDefinition dawDevice = device("DAW", controller("Modulation", "01", 0, 127));
        when(library.getDevice("DAW")).thenReturn(Optional.of(dawDevice));
        when(library.getDevices()).thenReturn(Map.of("MPK-261", sourceDevice, "Micron", targetDevice, "DAW", dawDevice));
        ModulationMatrix dawMatrix = new ModulationMatrix("DAW", "Micron", List.of(Map.of("Modulation", "VCA Attack")));
        settingsService.setModulationMatrices(List.of(dawMatrix));
        configuration.setSelectedInputs(List.of("MPK-261"));
        configuration.setSelectedOutput("Micron");
        MidiDeviceController source = ModulationMatrixResolver.findControllerByName(sourceDevice, "Modulation");
        MidiDeviceController target = ModulationMatrixResolver.findControllerByName(targetDevice, "FM 1");
        ModulationParameter sourceParameter = new ModulationParameter("MPK-261", source);
        ModulationParameter targetParameter = new ModulationParameter("Micron", target);
        ModulationMatrixDraft draft = new ModulationMatrixDraft(
                List.of(sourceParameter),
                List.of(targetParameter),
                List.of(new ModulationBinding(sourceParameter, targetParameter)),
                java.util.Set.of("MPK-261"), java.util.Set.of("Micron"), Map.of());

        service.save(draft);

        assertEquals(2, settingsService.getModulationMatrices()
                .size());
        assertTrue(settingsService.getModulationMatrices()
                .stream()
                .anyMatch(matrix -> matrix.getSourceDevice()
                        .equals("DAW") && matrix.asMap()
                                .equals(Map.of("Modulation", "VCA Attack"))));
    }

    @Test
    void loadDraftIgnoresBindingsWhoseControllerNoLongerExists() {
        sourceDevice.setInputMidiDevice("In MPK");
        targetDevice.setInputMidiDevice("In Micron");
        Map<String, MidiDeviceDefinition> devices = new LinkedHashMap<>();
        devices.put("MPK-261", sourceDevice);
        devices.put("Micron", targetDevice);
        when(library.getDevices()).thenReturn(devices);
        when(library.getDevice("MPK-261")).thenReturn(Optional.of(sourceDevice));
        when(library.getDevice("Micron")).thenReturn(Optional.of(targetDevice));
        configuration.setSelectedInputs(List.of("MPK-261"));
        configuration.setSelectedOutput("Micron");
        settingsService.setModulationMatrices(List.of(
                new ModulationMatrix("MPK-261", "Micron", List.of(
                        Map.of("Deleted Source", "FM 1"),
                        Map.of("Modulation", "Deleted Target"),
                        Map.of("Expression", "VCA Attack")))));

        ModulationMatrixDraft draft = service.loadDraft();

        assertEquals(List.of(new ModulationBinding(
                        new ModulationParameter("MPK-261", sourceDevice.getControllers()
                                .get(1)),
                        new ModulationParameter("Micron", targetDevice.getControllers()
                                .get(1)))),
                draft.bindings());
    }

    @Test
    void previewAppliesTheDraftLiveAndCancelRestoresMatricesAndControllers() {
        sourceDevice.setInputMidiDevice("In MPK");
        targetDevice.setInputMidiDevice("In Micron");
        when(library.getDevice("MPK-261")).thenReturn(Optional.of(sourceDevice));
        when(library.getDevice("Micron")).thenReturn(Optional.of(targetDevice));
        MidiDeviceDefinition dawDevice = device("DAW", controller("Modulation", "01", 0, 127));
        when(library.getDevice("DAW")).thenReturn(Optional.of(dawDevice));
        when(library.getDevices()).thenReturn(Map.of("MPK-261", sourceDevice, "Micron", targetDevice, "DAW", dawDevice));
        configuration.setSelectedInputs(List.of("MPK-261"));
        configuration.setSelectedOutput("Micron");
        ModulationMatrix originalMatrix = new ModulationMatrix("MPK-261", "Micron",
                List.of(Map.of("Modulation", "FM 1")));
        ModulationMatrix dawMatrix = new ModulationMatrix("DAW", "Micron",
                List.of(Map.of("Modulation", "VCA Attack")));
        settingsService.setModulationMatrices(List.of(originalMatrix, dawMatrix));
        MidiDeviceController learned = new MidiDeviceController(ControllerValueType.CC, "New CC", "14", 0, 127);
        MidiDeviceController targetAttack = ModulationMatrixResolver.findControllerByName(targetDevice, "VCA Attack");
        ModulationParameter sourceParameter = new ModulationParameter("MPK-261", learned);
        ModulationParameter targetParameter = new ModulationParameter("Micron", targetAttack);
        ModulationMatrixDraft draft = new ModulationMatrixDraft(
                List.of(sourceParameter),
                List.of(targetParameter),
                List.of(new ModulationBinding(sourceParameter, targetParameter)),
                java.util.Set.of("MPK-261"), java.util.Set.of("Micron"), Map.of());

        service.preview(draft);

        assertTrue(settingsService.getModulationMatrices()
                .stream()
                .anyMatch(matrix -> matrix.getSourceDevice()
                        .equals("MPK-261") && matrix.asMap()
                                .equals(Map.of("New CC", "VCA Attack"))));
        assertTrue(settingsService.getModulationMatrices()
                .stream()
                .anyMatch(matrix -> matrix.getSourceDevice()
                        .equals("DAW") && matrix.asMap()
                                .equals(Map.of("Modulation", "VCA Attack"))));
        assertTrue(sourceDevice.getControllers()
                .stream()
                .anyMatch(controller -> controller.getName()
                        .equals("New CC")));
        verify(midiRouter).refreshModulationMatrices();

        service.cancelPreview();

        assertEquals(2, settingsService.getModulationMatrices()
                .size());
        assertTrue(settingsService.getModulationMatrices()
                .stream()
                .anyMatch(matrix -> matrix.getSourceDevice()
                        .equals("MPK-261") && matrix.asMap()
                                .equals(Map.of("Modulation", "FM 1"))));
        assertTrue(settingsService.getModulationMatrices()
                .stream()
                .anyMatch(matrix -> matrix.getSourceDevice()
                        .equals("DAW") && matrix.asMap()
                                .equals(Map.of("Modulation", "VCA Attack"))));
        assertFalse(sourceDevice.getControllers()
                .stream()
                .anyMatch(controller -> controller.getName()
                        .equals("New CC")));
        verify(midiRouter, org.mockito.Mockito.times(2)).refreshModulationMatrices();
    }

    @Test
    void previewCreatesATemporaryDeviceForARawInputAndRemovesItOnCancel() {
        targetDevice.setInputMidiDevice("In Micron");
        Map<String, MidiDeviceDefinition> devices = new LinkedHashMap<>();
        devices.put("Micron", targetDevice);
        when(library.getDevice("Micron")).thenReturn(Optional.of(targetDevice));
        when(library.getDevice("Raw In")).thenReturn(Optional.empty());
        when(library.getDevices()).thenReturn(devices);
        configuration.setSelectedInputs(List.of("Raw In"));
        configuration.setSelectedOutput("Micron");
        MidiDeviceController learned = new MidiDeviceController(ControllerValueType.CC, "Modulation Wheel", "01", 0, 127);
        MidiDeviceController targetFm = ModulationMatrixResolver.findControllerByName(targetDevice, "FM 1");
        ModulationParameter sourceParameter = new ModulationParameter("Raw In", learned);
        ModulationParameter targetParameter = new ModulationParameter("Micron", targetFm);
        ModulationMatrixDraft draft = new ModulationMatrixDraft(
                List.of(sourceParameter),
                List.of(targetParameter),
                List.of(new ModulationBinding(sourceParameter, targetParameter)),
                java.util.Set.of("Raw In"), java.util.Set.of("Micron"), Map.of("Raw In", "Raw In"));

        service.preview(draft);

        MidiDeviceDefinition temporary = devices.get("Raw In");
        assertTrue(temporary != null);
        assertEquals("Raw In", temporary.getInputMidiDevice());
        assertEquals(1, temporary.getControllers()
                .size());
        assertTrue(settingsService.getModulationMatrices()
                .stream()
                .anyMatch(matrix -> matrix.getSourceDevice()
                        .equals("Raw In") && matrix.asMap()
                                .equals(Map.of("Modulation Wheel", "FM 1"))));

        service.cancelPreview();

        assertFalse(devices.containsKey("Raw In"));
    }

    @Test
    void saveRejectsASelfMapping() {
        MidiDeviceController modulation = ModulationMatrixResolver.findControllerByName(sourceDevice, "Modulation");
        MidiDeviceController expression = ModulationMatrixResolver.findControllerByName(sourceDevice, "Expression");
        ModulationParameter source = new ModulationParameter("MPK-261", modulation);
        ModulationParameter target = new ModulationParameter("MPK-261", expression);
        ModulationMatrixDraft draft = new ModulationMatrixDraft(List.of(source), List.of(target),
                List.of(new ModulationBinding(source, target)));

        assertThrows(MidiConfigError.class, () -> service.save(draft));
        assertTrue(settingsService.getModulationMatrices()
                .isEmpty());
    }

    @Test
    void saveRenamesAnExistingControllerInTheUserFile() throws IOException {
        sourceDevice.setBrand("Akai");
        sourceDevice.setDefinitionFile(tempDir.resolve("MPK-261.yml")
                .toFile());
        MidiDeviceController modulation = ModulationMatrixResolver.findControllerByName(sourceDevice, "Modulation");
        MidiDeviceController renamed = modulation.withName("Mod Wheel");
        MidiDeviceController fm = ModulationMatrixResolver.findControllerByName(targetDevice, "FM 1");
        ModulationParameter source = new ModulationParameter("MPK-261", renamed);
        ModulationParameter target = new ModulationParameter("Micron", fm);
        ModulationMatrixDraft draft = new ModulationMatrixDraft(List.of(source), List.of(target),
                List.of(new ModulationBinding(source, target)));

        service.save(draft);

        assertEquals(Map.of("Mod Wheel", "FM 1"), settingsService.getModulationMatrices()
                .getFirst()
                .asMap());
        assertTrue(sourceDevice.getControllers()
                .stream()
                .anyMatch(controller -> controller.getName()
                        .equals("Mod Wheel")));
        String userFile = Files.readString(tempDir.resolve("MPK-261-user.yml"));
        assertTrue(userFile.contains("01 | Mod Wheel | CC | 0 | 127"));
    }

    @Test
    void saveCreatesAUserDeviceForARawInputPort() throws IOException {
        when(library.getLibraryFolder()).thenReturn(tempDir.toFile());
        when(library.getDevice("Raw In")).thenReturn(Optional.empty());
        MidiDeviceController learned = new MidiDeviceController(ControllerValueType.CC, "CC 0x14", "14", 0, 127);
        MidiDeviceController fm = ModulationMatrixResolver.findControllerByName(targetDevice, "FM 1");
        ModulationParameter source = new ModulationParameter("Raw In", learned);
        ModulationParameter target = new ModulationParameter("Micron", fm);
        ModulationMatrixDraft draft = new ModulationMatrixDraft(
                List.of(source), List.of(target),
                List.of(new ModulationBinding(source, target)),
                java.util.Set.of("Raw In"), java.util.Set.of("Micron"),
                Map.of("Raw In", "Raw In"));

        List<String> createdDevices = service.save(draft);

        assertEquals(List.of("Raw In"), createdDevices);
        String content = Files.readString(tempDir.resolve("Raw In-user.yml"));
        assertTrue(content.contains("deviceName: \"Raw In\""));
        assertTrue(content.contains("inputMidiDevice: \"Raw In\""));
        assertTrue(content.contains("14 | CC 0x14 | CC | 0 | 127"));
        ArgumentCaptor<MidiDeviceDefinition> created = ArgumentCaptor.forClass(MidiDeviceDefinition.class);
        verify(library).addOrMergeDefinition(created.capture());
        assertEquals("Raw In", created.getValue()
                .getDeviceName());
        assertEquals("Raw In", created.getValue()
                .getInputMidiDevice());
        assertEquals(1, created.getValue()
                .getControllers()
                .size());
        assertEquals(Map.of("CC 0x14", "FM 1"), settingsService.getModulationMatrices()
                .getFirst()
                .asMap());
    }

    private MidiInPort port(String name) {
        return new com.hypercube.workshop.midiworkshop.api.ports.local.in.HardwareMidiInPort(name);
    }

    private static MidiDeviceDefinition device(String name, MidiDeviceController... controllers) {
        MidiDeviceDefinition device = new MidiDeviceDefinition();
        device.setDeviceName(name);
        device.setControllers(List.of(controllers));
        return device;
    }

    private static MidiDeviceController controller(String name, String identity, int min, int max) {
        ControllerValueType type = identity.length() == 4
                ? ControllerValueType.NRPN_MSB_LSB
                : ControllerValueType.CC;
        return new MidiDeviceController(type, name, identity, min, max);
    }
}
