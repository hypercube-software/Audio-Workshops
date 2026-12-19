package com.hypercube.mpm.app;

import com.hypercube.mpm.config.ConfigurationService;
import com.hypercube.mpm.config.Favorites;
import com.hypercube.mpm.config.ProjectConfiguration;
import com.hypercube.mpm.javafx.JavaFxTestSupport;
import com.hypercube.mpm.model.DeviceState;
import com.hypercube.mpm.model.DeviceStateId;
import com.hypercube.mpm.model.MainModel;
import com.hypercube.mpm.model.Patch;
import com.hypercube.util.javafx.model.ModelHelper;
import com.hypercube.workshop.midiworkshop.api.MidiPortsManager;
import com.hypercube.workshop.midiworkshop.api.ports.local.out.MidiOutPort;
import com.hypercube.workshop.midiworkshop.api.presets.MidiBankFormat;
import com.hypercube.workshop.midiworkshop.api.presets.MidiPresetCategory;
import com.hypercube.workshop.midiworkshop.api.sysex.library.MidiDeviceLibrary;
import com.hypercube.workshop.midiworkshop.api.sysex.library.device.MidiDeviceBank;
import com.hypercube.workshop.midiworkshop.api.sysex.library.device.MidiDeviceDefinition;
import com.hypercube.workshop.midiworkshop.api.sysex.library.device.MidiDeviceMode;
import com.hypercube.workshop.midiworkshop.api.sysex.library.device.MidiDevicePreset;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.lang.reflect.Field;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class PatchesManagerTest {
    private MainModel model;
    private DeviceState state;
    private PatchesManager patchesManager;
    private ConfigurationService configurationService;
    private MidiDeviceSyncService midiDeviceSyncService;

    @BeforeAll
    static void startJavaFX() throws Exception {
        JavaFxTestSupport.startToolkit();
    }

    @BeforeEach
    void setUp() throws Exception {
        model = MainModel.getObservableInstance();
        MidiDeviceDefinition device = forgeDevice();
        MidiDeviceLibrary library = mock(MidiDeviceLibrary.class);
        when(library.getDevice("TestSynth")).thenReturn(Optional.of(device));
        configurationService = new ConfigurationService(library, mock(MidiPortsManager.class));
        ProjectConfiguration configuration = new ProjectConfiguration();
        configuration.setMidiDeviceLibrary(library);
        setField(configurationService, "projectConfiguration", configuration);
        Favorites favorites = new Favorites();
        favorites.setFavorites(new ArrayList<>(List.of(
                new Patch(null, "TestSynth", "Mode1", "BankA", "Alpha", "Cat2", "01", null, 5, 4))));
        setField(configurationService, "favorites", favorites);
        midiDeviceSyncService = mock(MidiDeviceSyncService.class);
        patchesManager = new PatchesManager(configurationService, midiDeviceSyncService);

        state = ModelHelper.forgeMMVM(new DeviceState());
        state.setId(new DeviceStateId("TestSynth", "Mode1", 0));
        JavaFxTestSupport.runOnFxThread(() -> {
            model.getDeviceStates().clear();
            model.getDeviceStates().put(state.getId(), state);
            model.setCurrentDeviceState(state);
            model.setCurrentPatchNameFilter(null);
            model.setCurrentPatchScoreFilter(0);
        });
    }

    @AfterEach
    void tearDown() throws Exception {
        JavaFxTestSupport.runOnFxThread(() -> {
            model.getDeviceStates().clear();
            model.setCurrentDeviceState(null);
        });
    }

    @Test
    void refreshSortsPatchesAndAppliesFavoriteScores() throws Exception {
        JavaFxTestSupport.runOnFxThread(() -> patchesManager.refreshPatches());

        List<Patch> patches = model.getCurrentDeviceState().getCurrentSearchOutput();
        assertEquals(List.of("Alpha", "Beta", "Delta", "Gamma"),
                patches.stream().map(Patch::getName).toList());
        assertEquals(4, patches.getFirst().getScore());
        assertEquals(0, patches.get(1).getScore());
        // The list is handed over as an ObservableList so ModelHelper does not forge Patch copies
        assertTrue(patches instanceof javafx.collections.ObservableList);
        assertFalse(ModelHelper.isObservable(patches.getFirst()));
    }

    @Test
    void refreshAppliesScoreCategoryNameAndBankFilters() throws Exception {
        JavaFxTestSupport.runOnFxThread(() -> {
            model.setCurrentPatchScoreFilter(3);
            patchesManager.refreshPatches();
        });
        assertEquals(List.of("Alpha"), model.getCurrentDeviceState().getCurrentSearchOutput().stream().map(Patch::getName).toList());

        JavaFxTestSupport.runOnFxThread(() -> {
            model.setCurrentPatchScoreFilter(0);
            state.setCurrentSelectedCategories(List.of(MidiPresetCategory.of("Cat1")));
            state.setSelectedBankNames(List.of("BankA"));
            patchesManager.refreshPatches();
        });
        assertEquals(List.of("Beta", "Gamma"), model.getCurrentDeviceState().getCurrentSearchOutput().stream().map(Patch::getName).toList());

        JavaFxTestSupport.runOnFxThread(() -> {
            state.setCurrentSelectedCategories(List.of());
            state.setSelectedBankNames(List.of());
            model.setCurrentPatchNameFilter("AM");
            patchesManager.refreshPatches();
        });
        assertEquals(List.of("Gamma"), model.getCurrentDeviceState().getCurrentSearchOutput().stream().map(Patch::getName).toList());
    }

    @Test
    void selectingPatchClearsPatchStoredInAnotherModeOfSameDevice(@TempDir Path tempDir) throws Exception {
        configurationService.setConfigFile(tempDir.resolve("mpm-config.yml")
                .toFile());
        DeviceState oldModeState = ModelHelper.forgeMMVM(new DeviceState());
        oldModeState.setId(new DeviceStateId("TestSynth", "Mode0", 0));
        Patch oldModePatch = new Patch(null, "TestSynth", "Mode0", "BankA", "Old", "Cat1", "00", null, 0, 0);
        oldModeState.setCurrentPatch(oldModePatch);
        JavaFxTestSupport.runOnFxThread(() -> model.getDeviceStates()
                .put(oldModeState.getId(), oldModeState));

        Patch newPatch = new Patch(null, "TestSynth", "Mode1", "BankA", "New", "Cat1", "01", null, 0, 0);
        JavaFxTestSupport.runOnFxThread(() -> patchesManager.setCurrentPatch(newPatch));

        JavaFxTestSupport.runOnFxThread(() -> {
            assertEquals(null, oldModeState.getCurrentPatch());
            assertEquals(List.of(newPatch), configurationService.getProjectConfiguration()
                    .getSelectedPatches());
        });
    }

    @Test
    void selectingSamePatchAgainSendsItToTheDevice(@TempDir Path tempDir) throws Exception {
        configurationService.setConfigFile(tempDir.resolve("mpm-config.yml")
                .toFile());
        MidiOutPort port = mock(MidiOutPort.class);
        JavaFxTestSupport.runOnFxThread(() -> state.setMidiOutPort(port));
        Patch patch = new Patch(null, "TestSynth", "Mode1", "BankA", "New", "Cat1", "01", null, 0, 0);

        JavaFxTestSupport.runOnFxThread(() -> patchesManager.setCurrentPatch(patch));
        JavaFxTestSupport.runOnFxThread(() -> patchesManager.setCurrentPatch(patch));

        verify(midiDeviceSyncService, times(2)).selectPatch(any(MidiDeviceDefinition.class), eq(patch), eq(port));
    }

    private MidiDeviceDefinition forgeDevice() {
        File definitionFile = new File("test-device.yml");
        MidiDeviceDefinition device = new MidiDeviceDefinition();
        device.setDeviceName("TestSynth");
        device.setOutputMidiDevice("out");
        device.setPresetFormat(MidiBankFormat.NO_BANK_PRG);
        MidiDeviceMode mode = new MidiDeviceMode();
        mode.setName("Mode1");
        mode.setMidiChannels("0-15");
        MidiDeviceBank bankA = new MidiDeviceBank();
        bankA.setName("BankA");
        bankA.setChannel(1);
        bankA.setPresets(new ArrayList<>(List.of(
                MidiDevicePreset.of(definitionFile, MidiBankFormat.NO_BANK_PRG, "00 | Cat1 | Beta"),
                MidiDevicePreset.of(definitionFile, MidiBankFormat.NO_BANK_PRG, "01 | Cat2 | Alpha"),
                MidiDevicePreset.of(definitionFile, MidiBankFormat.NO_BANK_PRG, "02 | Cat1 | Gamma"))));
        MidiDeviceBank bankB = new MidiDeviceBank();
        bankB.setName("BankB");
        bankB.setChannel(1);
        bankB.setPresets(new ArrayList<>(List.of(
                MidiDevicePreset.of(definitionFile, MidiBankFormat.NO_BANK_PRG, "03 | Cat1 | Delta"))));
        Map<String, MidiDeviceBank> banks = new HashMap<>();
        banks.put("BankA", bankA);
        banks.put("BankB", bankB);
        mode.setBanks(banks);
        Map<String, MidiDeviceMode> modes = new HashMap<>();
        modes.put("Mode1", mode);
        device.setDeviceModes(modes);
        return device;
    }

    private static void setField(Object target, String name, Object value) throws Exception {
        Field field = target.getClass().getDeclaredField(name);
        field.setAccessible(true);
        field.set(target, value);
    }
}
