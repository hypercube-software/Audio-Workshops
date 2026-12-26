package com.hypercube.mpm.app;

import com.hypercube.mpm.config.ConfigurationService;
import com.hypercube.mpm.config.MpmSettingsService;
import com.hypercube.mpm.config.ProjectConfiguration;
import com.hypercube.mpm.javafx.JavaFxTestSupport;
import com.hypercube.mpm.model.DeviceState;
import com.hypercube.mpm.model.DeviceStateId;
import com.hypercube.mpm.model.MainModel;
import com.hypercube.mpm.model.Patch;
import com.hypercube.util.javafx.model.ModelHelper;
import com.hypercube.workshop.midiworkshop.api.MidiPortsManager;
import com.hypercube.workshop.midiworkshop.api.ports.local.out.MidiOutPort;
import com.hypercube.workshop.midiworkshop.api.sysex.library.MidiDeviceLibrary;
import com.hypercube.workshop.midiworkshop.api.sysex.library.device.MidiDeviceDefinition;
import com.hypercube.workshop.midiworkshop.api.sysex.library.device.MidiDeviceMode;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class DeviceStateManagerTest {
    private ConfigurationService configurationService;
    private PatchesManager patchesManager;
    private MidiDeviceSyncService midiDeviceSyncService;
    private MpmSettingsService mpmSettingsService;
    private MidiDeviceLibrary library;
    private MidiPortsManager portsManager;
    private ProjectConfiguration configuration;
    private DeviceStateManager manager;
    private MainModel model;
    private MidiDeviceDefinition device;

    @BeforeAll
    static void startJavaFX() throws Exception {
        JavaFxTestSupport.startToolkit();
    }

    @BeforeEach
    void setUp() throws Exception {
        model = MainModel.getObservableInstance();
        JavaFxTestSupport.runOnFxThread(() -> {
            model.getDeviceStates()
                    .clear();
            model.setCurrentDeviceState(null);
            model.setDeviceModes(List.of());
            model.setModeBanks(List.of());
            model.setModeCategories(List.of());
            model.setModeChannels(List.of());
        });
        configurationService = mock(ConfigurationService.class);
        patchesManager = mock(PatchesManager.class);
        midiDeviceSyncService = mock(MidiDeviceSyncService.class);
        mpmSettingsService = mock(MpmSettingsService.class);
        library = mock(MidiDeviceLibrary.class);
        portsManager = mock(MidiPortsManager.class);
        configuration = new ProjectConfiguration();
        configuration.setMidiDeviceLibrary(library);
        configuration.setMidiPortsManager(portsManager);
        device = forgeDevice();
        when(library.getDevice("TestSynth")).thenReturn(Optional.of(device));
        when(library.getDevices()).thenReturn(Map.of("TestSynth", device));
        when(portsManager.getInputs()).thenReturn(List.of());
        when(portsManager.getOutputs()).thenReturn(List.of());
        when(configurationService.getProjectConfiguration()).thenReturn(configuration);
        manager = new DeviceStateManager(configurationService, patchesManager, midiDeviceSyncService, mpmSettingsService);
    }

    @AfterEach
    void tearDown() throws Exception {
        JavaFxTestSupport.runOnFxThread(() -> {
            model.getDeviceStates()
                    .clear();
            model.setCurrentDeviceState(null);
            model.setDevices(List.of());
        });
    }

    @Test
    void modeChangeIsUiOnlyAndSendsNoMidi() throws Exception {
        DeviceState stateA = ModelHelper.forgeMMVM(new DeviceState());
        stateA.setId(new DeviceStateId("TestSynth", "A", 0));
        JavaFxTestSupport.runOnFxThread(() -> {
            model.getDeviceStates()
                    .put(stateA.getId(), stateA);
            model.setCurrentDeviceState(stateA);
            manager.onModeChanged("B");
        });

        JavaFxTestSupport.runOnFxThread(() -> {
            assertSame(model.getDeviceStates()
                    .get(new DeviceStateId("TestSynth", "B", 0)), model.getCurrentDeviceState());
            assertEquals("B", model.getCurrentDeviceState()
                    .getId()
                    .getMode());
            assertTrue(model.getCurrentDeviceState()
                    .isLastUsed());
            assertEquals(16, model.getModeChannels()
                    .size());
        });
        verifyNoInteractions(midiDeviceSyncService, patchesManager);
    }

    @Test
    void startupWithTotalRecallDisabledRestoresUiWithoutMidi() throws Exception {
        when(mpmSettingsService.isTotalRecallOnStart()).thenReturn(false);
        Patch patch = new Patch(null, "TestSynth", "B", "Bank", "Patch", "Category", "05", null, 0, 0);
        configuration.setSelectedPatches(List.of(patch));
        JavaFxTestSupport.runOnFxThread(() -> model.setDevices(List.of("TestSynth")));
        var recall = new java.util.concurrent.atomic.AtomicBoolean();

        JavaFxTestSupport.runOnFxThread(() -> recall.set(manager.initDevicesOnStartup()));

        assertFalse(recall.get());
        JavaFxTestSupport.runOnFxThread(() -> {
            DeviceState state = model.getDeviceStates()
                    .get(patch.getDeviceStateId());
            assertNotNull(state);
            assertEquals("Patch", state.getCurrentPatch()
                    .getName());
        });
        verifyNoInteractions(midiDeviceSyncService);
    }

    @Test
    void startupWithTotalRecallEnabledRestoresUiAndRequestsRecall() throws Exception {
        when(mpmSettingsService.isTotalRecallOnStart()).thenReturn(true);
        Patch patch = new Patch(null, "TestSynth", "B", "Bank", "Patch", "Category", "05", null, 0, 0);
        configuration.setSelectedPatches(List.of(patch));
        JavaFxTestSupport.runOnFxThread(() -> model.setDevices(List.of("TestSynth")));
        var recall = new java.util.concurrent.atomic.AtomicBoolean();

        JavaFxTestSupport.runOnFxThread(() -> recall.set(manager.initDevicesOnStartup()));

        assertTrue(recall.get());
        JavaFxTestSupport.runOnFxThread(() -> assertNotNull(model.getDeviceStates()
                .get(patch.getDeviceStateId())));
        verifyNoInteractions(midiDeviceSyncService);
    }

    @Test
    void restoreProjectFromConfigReplacesOldDeviceStates() throws Exception {
        DeviceState oldState = ModelHelper.forgeMMVM(new DeviceState());
        oldState.setId(new DeviceStateId("TestSynth", "A", 0));
        JavaFxTestSupport.runOnFxThread(() -> {
            model.getDeviceStates()
                    .put(oldState.getId(), oldState);
            model.setCurrentDeviceState(oldState);
        });
        Patch patch = new Patch(null, "TestSynth", "B", "Bank", "Patch", "Category", "05", null, 0, 0);
        configuration.setSelectedPatches(List.of(patch));

        JavaFxTestSupport.runOnFxThread(() -> manager.restoreProjectFromConfig());

        JavaFxTestSupport.runOnFxThread(() -> {
            assertNull(model.getDeviceStates()
                    .get(oldState.getId()));
            assertNotNull(model.getDeviceStates()
                    .get(patch.getDeviceStateId()));
            assertEquals("Patch", model.getDeviceStates()
                    .get(patch.getDeviceStateId())
                    .getCurrentPatch()
                    .getName());
        });
    }

    @Test
    void restoreDeviceStatesFromConfigSendsNoMidiAndKeepsObservableState() throws Exception {
        Patch patch = new Patch(null, "TestSynth", "B", "Bank", "Patch", "Category", "05", null, 0, 0);
        configuration.setSelectedPatches(List.of(patch));
        JavaFxTestSupport.runOnFxThread(() -> manager.restoreDeviceStatesFromConfig());

        JavaFxTestSupport.runOnFxThread(() -> {
            DeviceState state = model.getDeviceStates()
                    .get(patch.getDeviceStateId());
            assertNotNull(state);
            assertTrue(ModelHelper.isObservable(state));
            assertNotNull(state.getId());
            assertTrue(ModelHelper.isObservable(state.getId()));
            assertEquals("Patch", state.getCurrentPatch()
                    .getName());
            assertTrue(state.isLastUsed());
        });
        verifyNoInteractions(midiDeviceSyncService, patchesManager);
    }

    @Test
    void portsScanOpensTheOutputPortOfADeviceThatWasUnpluggedAtStartup() throws Exception {
        device.setOutputMidiDevice("Out");
        MidiOutPort outputPort = mock(MidiOutPort.class);
        when(outputPort.getName()).thenReturn("Out");
        when(portsManager.getOutput("Out")).thenReturn(Optional.of(outputPort));
        DeviceState state = ModelHelper.forgeMMVM(new DeviceState());
        state.setId(new DeviceStateId("TestSynth", "A", 0));
        JavaFxTestSupport.runOnFxThread(() -> {
            model.getDeviceStates()
                    .put(state.getId(), state);
        });

        manager.refreshAfterPortsScan();

        JavaFxTestSupport.runOnFxThread(() -> {
            assertEquals(List.of("TestSynth"), model.getDevices());
            assertSame(outputPort, state.getMidiOutPort());
        });
        verify(outputPort).open();
    }

    @Test
    void portsScanClearsTheOutputPortOfAnUnpluggedDevice() throws Exception {
        device.setOutputMidiDevice("Out");
        MidiOutPort oldPort = mock(MidiOutPort.class);
        DeviceState state = ModelHelper.forgeMMVM(new DeviceState());
        state.setId(new DeviceStateId("TestSynth", "A", 0));
        state.setMidiOutPort(oldPort);
        JavaFxTestSupport.runOnFxThread(() -> {
            model.getDeviceStates()
                    .put(state.getId(), state);
        });

        manager.refreshAfterPortsScan();

        assertNull(state.getMidiOutPort());
        assertTrue(model.getDevices()
                .isEmpty());
    }

    @Test
    void portsScanClearsTheSelectionWhenTheCurrentDeviceDisappears() throws Exception {
        device.setOutputMidiDevice("Out");
        MidiOutPort oldPort = mock(MidiOutPort.class);
        DeviceState state = ModelHelper.forgeMMVM(new DeviceState());
        state.setId(new DeviceStateId("TestSynth", "A", 0));
        state.setMidiOutPort(oldPort);
        state.setCurrentSearchOutput(List.of(new Patch(null, "TestSynth", "A", "Bank", "Patch", "Category", "05", null, 0, 0)));
        JavaFxTestSupport.runOnFxThread(() -> {
            model.getDeviceStates()
                    .put(state.getId(), state);
            model.setCurrentDeviceState(state);
            model.setSelectedDevice("TestSynth");
        });
        when(portsManager.getOutput("Out")).thenReturn(Optional.empty());

        JavaFxTestSupport.runOnFxThread(() -> {
            boolean selectionCleared = manager.refreshAfterPortsScan();

            assertTrue(selectionCleared);
            assertFalse(manager.refreshAfterPortsScan());
            assertNull(model.getCurrentDeviceState());
            assertNull(model.getSelectedDevice());
            assertTrue(model.getDeviceModes()
                    .isEmpty());
            assertTrue(state.getCurrentSearchOutput()
                    .isEmpty());
        });
    }

    private MidiDeviceDefinition forgeDevice() {
        MidiDeviceDefinition device = new MidiDeviceDefinition();
        device.setDeviceName("TestSynth");
        Map<String, MidiDeviceMode> modes = new HashMap<>();
        modes.put("A", forgeMode("A"));
        modes.put("B", forgeMode("B"));
        device.setDeviceModes(modes);
        return device;
    }

    private MidiDeviceMode forgeMode(String name) {
        MidiDeviceMode mode = new MidiDeviceMode();
        mode.setName(name);
        mode.setMidiChannels("0-15");
        return mode;
    }
}
