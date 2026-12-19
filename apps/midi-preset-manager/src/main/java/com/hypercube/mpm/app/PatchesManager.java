package com.hypercube.mpm.app;

import com.hypercube.mpm.config.ConfigurationService;
import com.hypercube.mpm.javafx.error.ApplicationError;
import com.hypercube.mpm.model.DeviceStateId;
import com.hypercube.mpm.model.MainModel;
import com.hypercube.mpm.model.Patch;
import com.hypercube.workshop.midiworkshop.api.ports.local.out.MidiOutPort;
import com.hypercube.workshop.midiworkshop.api.presets.MidiPresetCategory;
import com.hypercube.workshop.midiworkshop.api.sysex.library.device.MidiDeviceBank;
import com.hypercube.workshop.midiworkshop.api.sysex.library.device.MidiDeviceDefinition;
import com.hypercube.workshop.midiworkshop.api.sysex.library.device.MidiDeviceMode;
import com.hypercube.workshop.midiworkshop.api.sysex.library.device.MidiDevicePreset;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javafx.collections.FXCollections;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * This class is responsible to send patch changes to the device and handle favorites (when the user put a score on a patch)
 */
@Service
@Slf4j
public class PatchesManager {
    private final MainModel model;
    private final ConfigurationService configurationService;
    private final MidiDeviceSyncService midiDeviceSyncService;

    public PatchesManager(ConfigurationService configurationService, MidiDeviceSyncService midiDeviceSyncService) {
        this.configurationService = configurationService;
        this.midiDeviceSyncService = midiDeviceSyncService;
        this.model = MainModel.getObservableInstance();
    }

    /**
     * Update the view regarding the list of patches matching the current filters
     * <p>This operation is not trivial, it is not just a search, because we
     * need to merge 2 patches lists in one:</p>
     * <ul>
     *     <li>The list of patches from the current device mode. Those don't have a score</li>
     *     <li>The list of favorite patches from the user, with a given score on each of them</li>
     * </ul>
     * <p>This method also update the info bar on the bottom of the UI</p>
     */
    public void refreshPatches() {
        var cfg = configurationService.getProjectConfiguration();
        var currentState = model.getCurrentDeviceState();
        if (currentState == null) {
            log.warn("Nothing to search, currentDeviceState is null");
            return;
        }
        if (currentState.getId()
                .getName() == null) {
            return;
        }
        var device = cfg.getMidiDeviceLibrary()
                .getDevice(currentState.getId()
                        .getName())
                .orElseThrow();
        int channel = currentState.getId()
                .getChannel();
        log.info("Search patches for device '{}' and channel {}", device.getDeviceName(), channel);
        List<Patch> patches = List.of();

        String currentModeName = currentState.getId()
                .getMode();
        if (currentModeName != null) {
            log.info("Search patches for mode {} on channel {}", currentModeName, channel);
            // Note: it is possible that selectedBankNames is not yet updated at this point
            // so midiDeviceMode will be null because it points to the previous selected device
            List<String> selectedBankNames = currentState.getSelectedBankNames();
            Set<String> selectedBanks = selectedBankNames == null || selectedBankNames.isEmpty()
                    ? Set.of()
                    : new HashSet<>(selectedBankNames);
            Set<String> selectedCategories = currentState.getCurrentSelectedCategories()
                    .stream()
                    .map(MidiPresetCategory::name)
                    .collect(Collectors.toSet());
            String nameFilter = model.getCurrentPatchNameFilter();
            String lowerNameFilter = nameFilter == null ? null : nameFilter.toLowerCase();
            int minScore = model.getCurrentPatchScoreFilter();
            MidiDeviceMode midiDeviceMode = device.getDeviceModes()
                    .get(currentModeName);
            if (midiDeviceMode != null) {
                List<MidiDeviceBank> banksForChannel = midiDeviceMode
                        .getBanksForChannel(channel);
                log.info("Scan patches and filter patches from {} banks...", banksForChannel.size());
                int estimatedSize = 0;
                for (MidiDeviceBank bank : banksForChannel) {
                    if (selectedBanks.isEmpty() || selectedBanks.contains(bank.getName())) {
                        estimatedSize += bank.getPresets()
                                .size();
                    }
                }
                List<Patch> scanned = new ArrayList<>(estimatedSize);
                String deviceName = device.getDeviceName();
                Map<File, String> definitionPaths = new HashMap<>();
                for (MidiDeviceBank bank : banksForChannel) {
                    if (!selectedBanks.isEmpty() && !selectedBanks.contains(bank.getName())) {
                        continue;
                    }
                    for (MidiDevicePreset preset : bank.getPresets()) {
                        if (!selectedCategories.isEmpty() && !selectedCategories.contains(preset.category())) {
                            continue;
                        }
                        if (lowerNameFilter != null && !preset.name()
                                .toLowerCase()
                                .contains(lowerNameFilter)) {
                            continue;
                        }
                        File definitionFile = preset.definitionFile();
                        String definitionPath = definitionPaths.computeIfAbsent(definitionFile, File::getAbsolutePath);
                        Patch patch = new Patch(definitionPath, deviceName, currentModeName, bank.getName(), preset.name(), preset.category(), preset.command(), preset.filename(), channel, 0);
                        configurationService.getScoredPatchFromFavorite(patch);
                        if (patch.getScore() >= minScore) {
                            scanned.add(patch);
                        }
                    }
                }
                scanned.sort(Comparator.comparing(Patch::getName));
                patches = scanned;
            }
        }
        // Update the info bar
        model.setInfo("%s | MIDI OUT '%s' | %d patches".formatted(device.getDeviceName(), device.getOutputMidiDevice(), patches.size()));
        // store the search output in the current observable state
        // The list is already observable so ModelHelper does not forge one observable
        // copy of each Patch (Patch properties are not bound, the table cells are updated directly).
        currentState.setCurrentSearchOutput(FXCollections.observableArrayList(patches));
    }

    public void onPatchScoreChanged(Patch patch) {
        configurationService.updateFavorites(patch);
    }

    /**
     * Save the user selection to restore it when the application start
     */
    public void saveSelectedPatchToConfig(Patch selectedPatch) {
        var cfg = configurationService.getProjectConfiguration();
        final DeviceStateId stateId;
        final String selectedPatchDevice;
        final String selectedPatchMode;
        if (selectedPatch != null) {
            stateId = selectedPatch.getDeviceStateId();
            selectedPatchDevice = selectedPatch.getDevice();
            selectedPatchMode = selectedPatch.getMode();
        } else {
            stateId = model.getCurrentDeviceState()
                    .getId();
            selectedPatchDevice = null;
            selectedPatchMode = null;
        }

        cfg.addSelectedPatchToConfig(stateId, selectedPatch, selectedPatchDevice, selectedPatchMode);
        configurationService.saveConfig();
    }

    /**
     * Called when the user select a patch. Update the device accordingly via MIDI
     *
     * @param selectedPatch patch selected by the user
     */
    public void setCurrentPatch(Patch selectedPatch) {
        var currentState = model.getCurrentDeviceState();
        currentState.setCurrentPatch(selectedPatch);
        if (selectedPatch != null) {
            clearOtherModePatch(selectedPatch);
        }
        saveSelectedPatchToConfig(selectedPatch);
        schedulePatchOnDevice(selectedPatch);
    }

    /**
     * A device can only be in one mode at a time: selecting a patch in a mode clears the patches
     * stored for the other modes of the same device.
     */
    private void clearOtherModePatch(Patch selectedPatch) {
        model.getDeviceStates()
                .values()
                .forEach(state -> {
                    if (state.getId()
                            .getName()
                            .equals(selectedPatch.getDevice())
                            && !java.util.Objects.equals(state.getId()
                            .getMode(), selectedPatch.getMode())
                            && state.getCurrentPatch() != null) {
                        log.info("Clear patch '{}' from mode '{}' on device '{}' (device is now in mode '{}')",
                                state.getCurrentPatch()
                                        .getName(), state.getId()
                                        .getMode(), selectedPatch.getDevice(), selectedPatch.getMode());
                        state.setCurrentPatch(null);
                    }
                });
    }

    private void schedulePatchOnDevice(Patch selectedPatch) {
        if (selectedPatch == null) {
            return;
        }
        var cfg = configurationService.getProjectConfiguration();
        var device = cfg.getMidiDeviceLibrary()
                .getDevice(selectedPatch.getDevice())
                .orElseThrow();
        var state = model.getDeviceStates()
                .get(selectedPatch.getDeviceStateId());
        if (state == null) {
            state = model.getCurrentDeviceState();
        }
        MidiOutPort port = state == null ? null : state.getMidiOutPort();
        if (port == null) {
            log.info("Port not open: {}", device.getOutputMidiDevice());
            return;
        }
        midiDeviceSyncService.selectPatch(device, selectedPatch, port);
    }

    public void changePatchCategory(Patch patch, String newCategory) {
        var cfg = configurationService.getProjectConfiguration();
        var def = patch.getDefinitionFile();
        if (def == null) {
            return;
        }
        log.info("Update patch category '%s' in %s".formatted(newCategory, def.toString()));
        patch.setCategory(newCategory);
        if (def
                .endsWith(".yaml") || def
                .endsWith(".yml")) {
            MidiDevicePreset preset = cfg.getMidiDeviceLibrary()
                    .getDevice(patch.getDevice())
                    .flatMap(device -> device.getMode(patch.getMode()))
                    .flatMap(mode -> mode.getBank(patch.getBank()))
                    .flatMap(bank -> bank.getPresets()
                            .stream()
                            .filter(p -> p.command()
                                    .equals(patch.getCommand()))
                            .findFirst())
                    .get();
            preset.category(patch.getCategory());
            String prefix = "%s | ".formatted(patch.getCommand());
            String suffix = " | %s".formatted(patch.getName());
            try {
                Path definitionPath = Path.of(def);
                List<String> lines = Files.readAllLines(definitionPath);
                for (int i = 0; i < lines.size(); i++) {
                    String l = lines.get(i);
                    int idx1 = l.indexOf(prefix);
                    int idx2 = l.indexOf(suffix);
                    if (idx1 != -1 && idx2 != 2) {
                        log.info(l);
                        idx1 += prefix.length();
                        String newLine = l.substring(0, idx1) + patch.getCategory() + l.substring(idx2);
                        log.info(newLine);
                        lines.set(i, newLine);
                    }
                }
                Files.write(definitionPath, lines);
            } catch (IOException e) {
                throw new ApplicationError(e);
            }
        } else if (def
                .endsWith(".syx")) {
            MidiDevicePreset preset = cfg.getMidiDeviceLibrary()
                    .getDevice(patch.getDevice())
                    .flatMap(device -> device.getMode(patch.getMode()))
                    .flatMap(mode -> mode.getBank(patch.getBank()))
                    .flatMap(bank -> bank.getPresets()
                            .stream()
                            .filter(p -> p.filename()
                                    .equals(patch.getFilename()))
                            .findFirst())
                    .get();
            preset.category(patch.getCategory());
            String prefix = "%s,".formatted(patch.getCommand());
            String suffix = "] %s".formatted(patch.getName());
            int idx1 = def.indexOf(prefix);
            int idx2 = def.indexOf(suffix);
            if (idx1 != -1 && idx2 != 2) {
                idx1 += prefix.length();
                String filePath = def.substring(0, idx1) + patch.getCategory() + def.substring(idx2);
                File actual = new File(def);
                File newFile = new File(filePath);
                log.info("rename file to {}", filePath);
                if (actual.renameTo(newFile)) {
                    preset.definitionFile(newFile);
                    preset.filename(filePath);
                    patch.setDefinitionFile(filePath);
                    patch.setFilename(filePath);
                } else {
                    log.error("Unable to rename !");
                }
            }
        }
    }
}
