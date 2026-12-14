package com.hypercube.mpm.app;

import com.hypercube.mpm.config.ConfigurationService;
import com.hypercube.mpm.config.ModulationMatrix;
import com.hypercube.mpm.config.ProjectConfiguration;
import com.hypercube.mpm.midi.MidiRouter;
import com.hypercube.mpm.midi.ModulationBinding;
import com.hypercube.mpm.midi.ModulationMatrixDraft;
import com.hypercube.mpm.midi.ModulationMatrixResolver;
import com.hypercube.mpm.midi.ModulationParameter;
import com.hypercube.workshop.midiworkshop.api.errors.MidiConfigError;
import com.hypercube.workshop.midiworkshop.api.sysex.library.MidiDeviceLibrary;
import com.hypercube.workshop.midiworkshop.api.sysex.library.device.ControllerValueType;
import com.hypercube.workshop.midiworkshop.api.sysex.library.device.MidiDeviceController;
import com.hypercube.workshop.midiworkshop.api.sysex.library.device.MidiDeviceDefinition;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.doThrow;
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

    ProjectConfiguration configuration;
    MidiDeviceDefinition sourceDevice;
    MidiDeviceDefinition targetDevice;
    ModulationMatrixService service;

    @BeforeEach
    void setUp() {
        configuration = new ProjectConfiguration();
        sourceDevice = device("MPK-261",
                controller("Modulation", "01", 0, 127),
                controller("Expression", "0B", 0, 127));
        targetDevice = device("Micron",
                controller("FM 1", "0009", 0, 1000),
                controller("VCA Attack", "0042", 0, 255));
        when(library.getDevice("MPK-261")).thenReturn(java.util.Optional.of(sourceDevice));
        when(library.getDevice("Micron")).thenReturn(java.util.Optional.of(targetDevice));
        configuration.setMidiDeviceLibrary(library);
        when(configurationService.getProjectConfiguration()).thenReturn(configuration);
        service = new ModulationMatrixService(configurationService, midiRouter);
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

        verify(configurationService).saveConfig();
        verify(midiRouter).refreshModulationMatrices();
        assertEquals(1, configuration.getModulationMatrices()
                .size());
        ModulationMatrix matrix = configuration.getModulationMatrices()
                .getFirst();
        assertEquals("MPK-261", matrix.getSourceDevice());
        assertEquals("Micron", matrix.getTargetDevice());
        assertEquals(Map.of("Modulation", "FM 1"), matrix.asMap());
    }

    @Test
    void failedDiskSaveRestoresThePreviousMatrixAndSkipsRefresh() {
        ModulationMatrix previous = new ModulationMatrix("MPK-261", "Micron", List.of(Map.of("Modulation", "VCA Attack")));
        configuration.setModulationMatrices(List.of(previous));
        doThrow(new RuntimeException("disk full")).when(configurationService)
                .saveConfig();
        MidiDeviceController source = ModulationMatrixResolver.findControllerByName(sourceDevice, "Modulation");
        MidiDeviceController target = ModulationMatrixResolver.findControllerByName(targetDevice, "FM 1");
        ModulationMatrixDraft draft = new ModulationMatrixDraft(
                List.of(new ModulationParameter("MPK-261", source)),
                List.of(new ModulationParameter("Micron", target)),
                List.of(new ModulationBinding(
                        new ModulationParameter("MPK-261", source),
                        new ModulationParameter("Micron", target))));

        assertThrows(RuntimeException.class, () -> service.save(draft));

        assertEquals(List.of(previous), configuration.getModulationMatrices());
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
