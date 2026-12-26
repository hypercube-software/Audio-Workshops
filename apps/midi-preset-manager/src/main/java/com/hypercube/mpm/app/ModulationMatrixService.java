package com.hypercube.mpm.app;

import com.hypercube.mpm.config.ConfigurationService;
import com.hypercube.mpm.config.DeviceControllersYaml;
import com.hypercube.mpm.config.ModulationMatrix;
import com.hypercube.mpm.config.MpmFolders;
import com.hypercube.mpm.config.MpmSettingsService;
import com.hypercube.mpm.config.ProjectConfiguration;
import com.hypercube.mpm.midi.MidiControllerMapping;
import com.hypercube.mpm.midi.MidiInputs;
import com.hypercube.mpm.midi.MidiRouter;
import com.hypercube.mpm.midi.ModulationBinding;
import com.hypercube.mpm.midi.ModulationMatrixDraft;
import com.hypercube.mpm.midi.ModulationMatrixKind;
import com.hypercube.mpm.midi.ModulationMatrixResolver;
import com.hypercube.mpm.midi.ModulationParameter;
import com.hypercube.workshop.midiworkshop.api.errors.MidiConfigError;
import com.hypercube.workshop.midiworkshop.api.presets.MidiBankFormat;
import com.hypercube.workshop.midiworkshop.api.sysex.library.MidiDeviceLibrary;
import com.hypercube.workshop.midiworkshop.api.sysex.library.device.ControllerKey;
import com.hypercube.workshop.midiworkshop.api.sysex.library.device.MidiDeviceController;
import com.hypercube.workshop.midiworkshop.api.sysex.library.device.MidiDeviceDefinition;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * Load and save the modulation matrices and refresh the live MIDI transformers.
 * <p>The JavaFX dialog works on its own observable ViewModel and only exchanges plain
 * {@link ModulationMatrixDraft} data with this service. Source parameters come from the main
 * window Inputs section (plus the DAW), target parameters from every library device. A device is
 * never mapped to itself.</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ModulationMatrixService {
    private final ConfigurationService configurationService;
    private final MidiRouter midiRouter;
    private final MpmSettingsService mpmSettingsService;
    /**
     * State captured while the modulation matrix dialog is open, so changes can be previewed live
     * on the MIDI router and rolled back when the dialog is cancelled.
     */
    private boolean previewActive;
    private List<ModulationMatrix> previewOriginalMatrices = List.of();
    private final Map<String, List<MidiDeviceController>> previewOriginalControllers = new LinkedHashMap<>();
    private final Map<String, MidiDeviceDefinition> previewNewDevices = new LinkedHashMap<>();

    /**
     * Build the draft shown by the modulation matrix dialog for the selected Inputs and the
     * selected device.
     */
    public ModulationMatrixDraft loadDraft() {
        return loadDraft(ModulationMatrixKind.INPUTS);
    }

    /**
     * Build the draft shown by the modulation matrix dialog from the device library, the
     * configuration and the active routing. Sources are only the selected Inputs (or the DAW for
     * {@link ModulationMatrixKind#DAW}); the target is only the device selected in the main window.
     */
    public ModulationMatrixDraft loadDraft(ModulationMatrixKind kind) {
        ModulationMatrixKind matrixKind = kind == null ? ModulationMatrixKind.INPUTS : kind;
        ProjectConfiguration cfg = configurationService.getProjectConfiguration();
        MidiDeviceLibrary library = cfg.getMidiDeviceLibrary();

        MidiDeviceDefinition selectedTarget = selectedTargetDevice(cfg, library);
        Map<String, MidiDeviceDefinition> sourceDevices = new LinkedHashMap<>();
        if (matrixKind == ModulationMatrixKind.DAW) {
            library.getDevice(MidiDeviceDefinition.DAW_DEVICE_NAME)
                    .ifPresent(daw -> sourceDevices.put(daw.getDeviceName(), daw));
        } else {
            for (String selectedInput : Optional.ofNullable(cfg.getSelectedInputs())
                    .orElse(List.of())) {
                MidiDeviceDefinition sourceDevice = MidiInputs.resolveDevice(library, selectedInput);
                if (sourceDevice != null) {
                    sourceDevices.putIfAbsent(sourceDevice.getDeviceName(), sourceDevice);
                }
            }
        }

        Map<String, MidiDeviceDefinition> targetDevices = new LinkedHashMap<>();
        if (selectedTarget != null) {
            targetDevices.put(selectedTarget.getDeviceName(), selectedTarget);
        }

        sourceDevices.values()
                .forEach(ModulationMatrixResolver::validateUniqueControllerNames);
        targetDevices.values()
                .forEach(ModulationMatrixResolver::validateUniqueControllerNames);

        List<ModulationParameter> sourceParameters = parametersOf(sourceDevices.values());
        List<ModulationParameter> targetParameters = parametersOf(targetDevices.values());

        List<ModulationMatrix> matrices = mpmSettingsService.getModulationMatrices();
        Set<MatrixPair> configuredPairs = new LinkedHashSet<>();
        List<ModulationBinding> bindings = new ArrayList<>();
        Set<String> sourceNames = sourceDevices.keySet();
        Set<String> targetNames = targetDevices.keySet();
        for (ModulationMatrix matrix : matrices) {
            if (Objects.equals(matrix.getSourceDevice(), matrix.getTargetDevice())) {
                log.warn("Ignoring modulation matrix {} -> {}: a device cannot be mapped to itself",
                        matrix.getSourceDevice(), matrix.getTargetDevice());
                continue;
            }
            if (!sourceNames.contains(matrix.getSourceDevice()) || !targetNames.contains(matrix.getTargetDevice())) {
                continue;
            }
            MidiDeviceDefinition sourceDevice = library.getDevice(matrix.getSourceDevice())
                    .orElse(null);
            MidiDeviceDefinition targetDevice = library.getDevice(matrix.getTargetDevice())
                    .orElse(null);
            if (sourceDevice == null || targetDevice == null) {
                log.warn("Ignoring modulation matrix {} -> {}: unknown device", matrix.getSourceDevice(), matrix.getTargetDevice());
                continue;
            }
            ModulationMatrixResolver.validateUniqueControllerNames(sourceDevice);
            ModulationMatrixResolver.validateUniqueControllerNames(targetDevice);
            configuredPairs.add(new MatrixPair(sourceDevice.getDeviceName(), targetDevice.getDeviceName()));
            addBindings(bindings, sourceDevice, targetDevice,
                    ModulationMatrixResolver.resolve(sourceDevice, targetDevice, List.of(matrix)));
        }

        for (MatrixPair activePair : activePairs(cfg, library, matrixKind)) {
            if (configuredPairs.contains(activePair)) {
                continue;
            }
            MidiDeviceDefinition sourceDevice = library.getDevice(activePair.sourceDevice())
                    .orElse(null);
            MidiDeviceDefinition targetDevice = library.getDevice(activePair.targetDevice())
                    .orElse(null);
            if (sourceDevice == null || targetDevice == null) {
                continue;
            }
            addBindings(bindings, sourceDevice, targetDevice,
                    ModulationMatrixResolver.autoMappings(sourceDevice, targetDevice));
        }
        return new ModulationMatrixDraft(
                sourceParameters,
                targetParameters,
                bindings,
                new LinkedHashSet<>(sourceDevices.keySet()),
                new LinkedHashSet<>(targetDevices.keySet()),
                Map.of(),
                matrixKind);
    }

    /**
     * Persist the edited draft into the project configuration and refresh the active transformers.
     * <p>New or renamed controllers are written to the {@code <device>-user.yml} files. Devices
     * created from a raw input port during MIDI learn are written as new user definitions.</p>
     */
    /**
     * Apply the draft live to the configuration and the MIDI router without writing any file.
     * The original matrices and device controllers are captured on the first preview so
     * {@link #cancelPreview()} can restore them.
     */
    public synchronized void preview(ModulationMatrixDraft draft) {
        if (draft == null) {
            return;
        }
        ProjectConfiguration cfg = configurationService.getProjectConfiguration();
        MidiDeviceLibrary library = cfg.getMidiDeviceLibrary();
        if (library == null) {
            return;
        }
        if (!previewActive) {
            previewActive = true;
            previewOriginalMatrices = new ArrayList<>(mpmSettingsService.getModulationMatrices());
            previewOriginalControllers.clear();
            previewNewDevices.clear();
        }
        applyPreviewControllers(library, draft);
        Set<MatrixPair> scopePairs = scopePairs(draft);
        Map<MatrixPair, List<ModulationMatrixBindingEntry>> entriesByPair = new LinkedHashMap<>();
        for (MatrixPair activePair : activePairs(cfg, library, draft.kind())) {
            entriesByPair.putIfAbsent(activePair, new ArrayList<>());
        }
        for (MatrixPair scopePair : scopePairs) {
            entriesByPair.putIfAbsent(scopePair, new ArrayList<>());
        }
        Set<String> seenBindings = new HashSet<>();
        for (ModulationBinding binding : draft.bindings()) {
            if (binding == null || binding.source() == null || binding.target() == null
                    || binding.source().controller() == null || binding.target().controller() == null) {
                continue;
            }
            String sourceDevice = binding.source().deviceName();
            String targetDevice = binding.target().deviceName();
            if (sourceDevice == null || targetDevice == null || sourceDevice.equals(targetDevice)) {
                continue;
            }
            String sourceKey = sourceDevice + "\u0000" + targetDevice + "\u0000" + binding.source()
                    .controller()
                    .getKey() + "\u0000" + binding.target()
                            .controller()
                            .getKey();
            if (!seenBindings.add(sourceKey)) {
                continue;
            }
            MatrixPair pair = new MatrixPair(sourceDevice, targetDevice);
            entriesByPair.computeIfAbsent(pair, key -> new ArrayList<>())
                    .add(new ModulationMatrixBindingEntry(binding.source().controller(), binding.target().controller()));
        }
        Map<MatrixPair, ModulationMatrix> preserved = preservedMatrices(previewOriginalMatrices, scopePairs, library);
        Map<String, List<MidiDeviceController>> previewControllers = new LinkedHashMap<>();
        collectDraftControllers(draft).forEach((deviceName, controllers) -> previewControllers.put(deviceName,
                new ArrayList<>(controllers.values())));
        mpmSettingsService.setModulationMatrices(buildMatrices(entriesByPair, preserved, previewControllers));
        midiRouter.refreshModulationMatrices();
    }

    /**
     * Restore the matrices and controllers captured before the first {@link #preview} call.
     */
    public synchronized void cancelPreview() {
        if (!previewActive) {
            return;
        }
        ProjectConfiguration cfg = configurationService.getProjectConfiguration();
        MidiDeviceLibrary library = cfg.getMidiDeviceLibrary();
        mpmSettingsService.setModulationMatrices(new ArrayList<>(previewOriginalMatrices));
        restorePreviewControllers(library);
        removePreviewNewDevices(library);
        clearPreview();
        midiRouter.refreshModulationMatrices();
    }

    private void clearPreview() {
        previewActive = false;
        previewOriginalMatrices = List.of();
        previewOriginalControllers.clear();
        previewNewDevices.clear();
    }

    private void removePreviewNewDevices(MidiDeviceLibrary library) {
        if (library != null && library.getDevices() != null) {
            previewNewDevices.keySet()
                    .forEach(library.getDevices()::remove);
        }
        previewNewDevices.clear();
    }

    private void applyPreviewControllers(MidiDeviceLibrary library, ModulationMatrixDraft draft) {
        Map<String, LinkedHashMap<ControllerKey, MidiDeviceController>> draftControllers = collectDraftControllers(draft);
        for (Map.Entry<String, LinkedHashMap<ControllerKey, MidiDeviceController>> entry : draftControllers.entrySet()) {
            MidiDeviceDefinition existing = library.getDevice(entry.getKey())
                    .orElse(null);
            if (existing == null || previewNewDevices.containsKey(entry.getKey())) {
                String rawPort = draft.rawInputDevices()
                        .get(entry.getKey());
                if (rawPort == null) {
                    continue;
                }
                MidiDeviceDefinition temporary = previewNewDevices.get(entry.getKey());
                if (temporary == null) {
                    temporary = new MidiDeviceDefinition();
                    temporary.setDeviceName(entry.getKey());
                    temporary.setInputMidiDevice(rawPort);
                    previewNewDevices.put(entry.getKey(), temporary);
                    library.getDevices()
                            .put(entry.getKey(), temporary);
                }
                temporary.setControllers(new ArrayList<>(entry.getValue()
                        .values()));
                continue;
            }
            List<MidiDeviceController> original = previewOriginalControllers.computeIfAbsent(entry.getKey(),
                    key -> existing.getControllers() == null ? new ArrayList<>() : new ArrayList<>(existing.getControllers()));
            LinkedHashMap<ControllerKey, MidiDeviceController> merged = new LinkedHashMap<>();
            original.forEach(controller -> {
                if (controller != null) {
                    merged.put(controller.getKey(), controller);
                }
            });
            entry.getValue()
                    .forEach((key, controller) -> merged.put(key, controller));
            existing.setControllers(new ArrayList<>(merged.values()));
        }
    }

    private void restorePreviewControllers(MidiDeviceLibrary library) {
        if (library == null) {
            previewOriginalControllers.clear();
            return;
        }
        previewOriginalControllers.forEach((deviceName, controllers) -> library.getDevice(deviceName)
                .ifPresent(device -> device.setControllers(new ArrayList<>(controllers))));
        previewOriginalControllers.clear();
    }

    private Map<MatrixPair, ModulationMatrix> preservedMatrices(List<ModulationMatrix> matrices,
                                                                 Set<MatrixPair> scopePairs,
                                                                 MidiDeviceLibrary library) {
        Map<MatrixPair, ModulationMatrix> preserved = new LinkedHashMap<>();
        for (ModulationMatrix matrix : matrices) {
            if (matrix == null || Objects.equals(matrix.getSourceDevice(), matrix.getTargetDevice())) {
                continue;
            }
            if (library.getDevice(matrix.getSourceDevice())
                    .isEmpty()
                    || library.getDevice(matrix.getTargetDevice())
                            .isEmpty()) {
                continue;
            }
            MatrixPair pair = new MatrixPair(matrix.getSourceDevice(), matrix.getTargetDevice());
            if (!scopePairs.contains(pair)) {
                preserved.putIfAbsent(pair, matrix);
            }
        }
        return preserved;
    }

    public synchronized List<String> save(ModulationMatrixDraft draft) {
        if (draft == null) {
            throw new MidiConfigError("No modulation matrix to save");
        }
        ProjectConfiguration cfg = configurationService.getProjectConfiguration();
        MidiDeviceLibrary library = cfg.getMidiDeviceLibrary();
        if (previewActive) {
            mpmSettingsService.setModulationMatrices(new ArrayList<>(previewOriginalMatrices));
            restorePreviewControllers(library);
            removePreviewNewDevices(library);
            clearPreview();
        }
        List<ModulationMatrix> previous = new ArrayList<>(mpmSettingsService.getModulationMatrices());

        Map<String, LinkedHashMap<ControllerKey, MidiDeviceController>> draftControllersByDevice = collectDraftControllers(draft);
        Map<String, List<MidiDeviceController>> previousControllers = new LinkedHashMap<>();
        Map<String, List<MidiDeviceController>> effectiveControllers = new HashMap<>();
        Map<String, List<MidiDeviceController>> overridesByDevice = new LinkedHashMap<>();
        Map<String, MidiDeviceDefinition> newDevices = new LinkedHashMap<>();

        for (Map.Entry<String, LinkedHashMap<ControllerKey, MidiDeviceController>> entry : draftControllersByDevice.entrySet()) {
            String deviceName = entry.getKey();
            MidiDeviceDefinition existing = library.getDevice(deviceName)
                    .orElse(null);
            if (existing == null) {
                String rawPort = draft.rawInputDevices()
                        .get(deviceName);
                if (rawPort == null) {
                    throw new MidiConfigError("Device '%s' is not defined".formatted(deviceName));
                }
                MidiDeviceDefinition created = new MidiDeviceDefinition();
                created.setDeviceName(deviceName);
                created.setBrand("");
                created.setPresetFormat(MidiBankFormat.NO_BANK_PRG);
                created.setInputMidiDevice(rawPort);
                List<MidiDeviceController> controllers = new ArrayList<>(entry.getValue()
                        .values());
                created.setControllers(controllers);
                validateUniqueNames(created);
                newDevices.put(deviceName, created);
                effectiveControllers.put(deviceName, controllers);
                overridesByDevice.put(deviceName, controllers);
                continue;
            }
            List<MidiDeviceController> oldList = existing.getControllers() == null
                    ? List.of()
                    : List.copyOf(existing.getControllers());
            previousControllers.put(deviceName, oldList);
            LinkedHashMap<ControllerKey, MidiDeviceController> merged = new LinkedHashMap<>();
            oldList.forEach(controller -> merged.put(controller.getKey(), controller));
            List<MidiDeviceController> overrides = new ArrayList<>();
            for (MidiDeviceController controller : entry.getValue()
                    .values()) {
                MidiDeviceController previousController = merged.get(controller.getKey());
                if (previousController == null || !sameDefinition(previousController, controller)) {
                    merged.put(controller.getKey(), controller);
                    overrides.add(controller);
                }
            }
            MidiDeviceDefinition candidate = existing;
            List<MidiDeviceController> mergedList = new ArrayList<>(merged.values());
            validateUniqueNames(candidate.getDeviceName(), mergedList);
            effectiveControllers.put(deviceName, mergedList);
            if (!overrides.isEmpty()) {
                overridesByDevice.put(deviceName, overrides);
            }
        }

        Set<MatrixPair> scopePairs = scopePairs(draft);
        Map<MatrixPair, ModulationMatrix> preserved = new LinkedHashMap<>();
        for (ModulationMatrix matrix : previous) {
            if (Objects.equals(matrix.getSourceDevice(), matrix.getTargetDevice())) {
                log.warn("Dropping self mapping matrix {} -> {}", matrix.getSourceDevice(), matrix.getTargetDevice());
            }
        }
        preserved.putAll(preservedMatrices(previous, scopePairs, library));

        Map<MatrixPair, List<ModulationMatrixBindingEntry>> entriesByPair = new LinkedHashMap<>();
        for (MatrixPair activePair : activePairs(cfg, library, draft.kind())) {
            entriesByPair.putIfAbsent(activePair, new ArrayList<>());
        }
        for (MatrixPair scopePair : scopePairs) {
            entriesByPair.putIfAbsent(scopePair, new ArrayList<>());
        }

        Set<String> seenBindingsPerPair = new HashSet<>();
        for (ModulationBinding binding : draft.bindings()) {
            ModulationParameter source = binding.source();
            ModulationParameter target = binding.target();
            if (source == null || target == null || source.controller() == null || target.controller() == null) {
                throw new MidiConfigError("Invalid empty modulation binding");
            }
            if (Objects.equals(source.deviceName(), target.deviceName())) {
                throw new MidiConfigError("Device '%s' cannot be mapped to itself".formatted(source.deviceName()));
            }
            MidiDeviceDefinition sourceDevice = requireDevice(library, newDevices, source.deviceName());
            MidiDeviceDefinition targetDevice = requireDevice(library, newDevices, target.deviceName());
            List<MidiDeviceController> sourceControllers = controllersOf(sourceDevice.getDeviceName(), effectiveControllers, sourceDevice);
            List<MidiDeviceController> targetControllers = controllersOf(targetDevice.getDeviceName(), effectiveControllers, targetDevice);
            MidiDeviceController sourceController = requireController(sourceDevice, sourceControllers, source.controller());
            MidiDeviceController targetController = requireController(targetDevice, targetControllers, target.controller());
            MatrixPair pair = new MatrixPair(sourceDevice.getDeviceName(), targetDevice.getDeviceName());
            String sourceKey = pair.sourceDevice() + "\u0000" + pair.targetDevice() + "\u0000" + sourceController.getKey()
                    + "\u0000" + targetController.getKey();
            if (!seenBindingsPerPair.add(sourceKey)) {
                throw new MidiConfigError("Source controller '%s' is already mapped to target controller '%s' on device '%s'".formatted(
                        source.label(),
                        targetController.getName(),
                        targetDevice.getDeviceName()));
            }
            entriesByPair.computeIfAbsent(pair, key -> new ArrayList<>())
                    .add(new ModulationMatrixBindingEntry(sourceController, targetController));
        }

        List<ModulationMatrix> updated = buildMatrices(entriesByPair, preserved, effectiveControllers);

        // Snapshot files we may rewrite so a failure can roll everything back.
        Map<File, byte[]> fileSnapshots = new LinkedHashMap<>();
        List<File> createdFiles = new ArrayList<>();
        try {
            for (Map.Entry<String, List<MidiDeviceController>> entry : overridesByDevice.entrySet()) {
                MidiDeviceDefinition device = newDevices.get(entry.getKey());
                if (device != null) {
                    File folder = libraryFolder(library);
                    File file = new File(folder, device.getDeviceName() + "-user.yml");
                    device.setDefinitionFile(file);
                    snapshot(file, fileSnapshots, createdFiles);
                    DeviceControllersYaml.writeNewDevice(file, device);
                } else {
                    MidiDeviceDefinition existing = requireDevice(library, newDevices, entry.getKey());
                    File userFile = DeviceControllersYaml.userFileFor(existing);
                    snapshot(userFile, fileSnapshots, createdFiles);
                    DeviceControllersYaml.saveOverrides(existing, entry.getValue());
                }
            }
            snapshot(MpmFolders.getSettingsFile(), fileSnapshots, createdFiles);
            mpmSettingsService.setModulationMatrices(updated);
            mpmSettingsService.save();
        } catch (RuntimeException e) {
            mpmSettingsService.setModulationMatrices(previous);
            restoreFiles(fileSnapshots, createdFiles);
            throw e;
        }

        // Commit in-memory state only once every file is safely written.
        previousControllers.forEach((deviceName, oldList) -> library.getDevice(deviceName)
                .ifPresent(device -> device.setControllers(effectiveControllers.get(deviceName))));
        newDevices.values()
                .forEach(library::addOrMergeDefinition);

        log.info("Saved modulation matrices ({} pair(s), {} binding(s))",
                updated.size(),
                draft.bindings()
                        .size());
        midiRouter.refreshModulationMatrices();
        return new ArrayList<>(newDevices.keySet());
    }

    private List<ModulationMatrix> buildMatrices(Map<MatrixPair, List<ModulationMatrixBindingEntry>> entriesByPair,
                                                 Map<MatrixPair, ModulationMatrix> preserved,
                                                 Map<String, List<MidiDeviceController>> controllersByDevice) {
        List<ModulationMatrix> updated = new ArrayList<>();
        List<Map.Entry<MatrixPair, List<ModulationMatrixBindingEntry>>> sortedEntries = new ArrayList<>(entriesByPair.entrySet());
        sortedEntries.sort(Comparator.comparing((Map.Entry<MatrixPair, List<ModulationMatrixBindingEntry>> entry) -> entry.getKey()
                        .sourceDevice(), String.CASE_INSENSITIVE_ORDER)
                .thenComparing(entry -> entry.getKey()
                        .targetDevice(), String.CASE_INSENSITIVE_ORDER));
        for (Map.Entry<MatrixPair, List<ModulationMatrixBindingEntry>> entry : sortedEntries) {
            String sourceDevice = entry.getKey()
                    .sourceDevice();
            String targetDevice = entry.getKey()
                    .targetDevice();
            List<Map<String, String>> mappings = entry.getValue()
                    .stream()
                    .sorted(Comparator.comparing((ModulationMatrixBindingEntry bindingEntry) -> bindingEntry.sourceController()
                            .getName(), String.CASE_INSENSITIVE_ORDER)
                            .thenComparing(bindingEntry -> bindingEntry.targetController()
                                    .getName(), String.CASE_INSENSITIVE_ORDER))
                    .map(bindingEntry -> {
                        Map<String, String> mapping = new LinkedHashMap<>();
                        mapping.put(controllerReference(sourceDevice, bindingEntry.sourceController(), controllersByDevice),
                                controllerReference(targetDevice, bindingEntry.targetController(), controllersByDevice));
                        return mapping;
                    })
                    .toList();
            updated.add(new ModulationMatrix(sourceDevice, targetDevice, mappings));
        }
        if (preserved != null) {
            preserved.values()
                    .stream()
                    .filter(matrix -> updated.stream()
                            .noneMatch(existing -> Objects.equals(existing.getSourceDevice(), matrix.getSourceDevice())
                                    && Objects.equals(existing.getTargetDevice(), matrix.getTargetDevice())))
                    .forEach(updated::add);
        }
        updated.sort(Comparator.comparing(ModulationMatrix::getSourceDevice, String.CASE_INSENSITIVE_ORDER)
                .thenComparing(ModulationMatrix::getTargetDevice, String.CASE_INSENSITIVE_ORDER));
        return updated;
    }

    /**
     * Use the plain controller name when it is unique in its device, and add a type suffix when
     * another controller of the same device shares the same name, so the saved mapping stays
     * unambiguous (for instance {@code Filter Cutoff [SYSEX]}).
     */
    private String controllerReference(String deviceName,
                                       MidiDeviceController controller,
                                       Map<String, List<MidiDeviceController>> controllersByDevice) {
        List<MidiDeviceController> controllers = controllersByDevice.getOrDefault(deviceName, List.of());
        long sameName = controllers.stream()
                .filter(candidate -> candidate != null && Objects.equals(candidate.getName(), controller.getName()))
                .count();
        if (sameName > 1) {
            return controller.getName() + " [" + controller.getType()
                    .name() + "]";
        }
        return controller.getName();
    }

    private void snapshot(File file, Map<File, byte[]> snapshots, List<File> createdFiles) {
        if (snapshots.containsKey(file)) {
            return;
        }
        try {
            if (file.exists()) {
                snapshots.put(file, Files.readAllBytes(file.toPath()));
            } else {
                snapshots.put(file, null);
                createdFiles.add(file);
            }
        } catch (IOException e) {
            throw new MidiConfigError("Unable to read '%s' before saving".formatted(file), e);
        }
    }

    private void restoreFiles(Map<File, byte[]> snapshots, List<File> createdFiles) {
        for (File created : createdFiles) {
            try {
                Files.deleteIfExists(created.toPath());
            } catch (IOException e) {
                log.error("Unable to delete '{}' during rollback", created, e);
            }
        }
        snapshots.forEach((file, content) -> {
            if (content == null) {
                return;
            }
            try {
                Files.createDirectories(file.getParentFile()
                        .toPath());
                Files.write(file.toPath(), content);
            } catch (IOException e) {
                log.error("Unable to restore '{}' during rollback", file, e);
            }
        });
    }

    private File libraryFolder(MidiDeviceLibrary library) {
        File folder = library.getLibraryFolder();
        if (folder != null) {
            return folder;
        }
        return libraryDevices(library).values()
                .stream()
                .map(MidiDeviceDefinition::getDefinitionFile)
                .filter(Objects::nonNull)
                .map(File::getParentFile)
                .filter(Objects::nonNull)
                .findFirst()
                .orElseThrow(() -> new MidiConfigError("Device library folder is unknown"));
    }

    private Map<String, LinkedHashMap<ControllerKey, MidiDeviceController>> collectDraftControllers(ModulationMatrixDraft draft) {
        Map<String, LinkedHashMap<ControllerKey, MidiDeviceController>> result = new LinkedHashMap<>();
        List<ModulationParameter> parameters = new ArrayList<>();
        parameters.addAll(draft.sourceParameters());
        parameters.addAll(draft.targetParameters());
        for (ModulationParameter parameter : parameters) {
            if (parameter == null || parameter.deviceName() == null || parameter.controller() == null) {
                continue;
            }
            result.computeIfAbsent(parameter.deviceName(), key -> new LinkedHashMap<>())
                    .putIfAbsent(parameter.controller()
                            .getKey(), parameter.controller());
        }
        return result;
    }

    private boolean sameDefinition(MidiDeviceController left, MidiDeviceController right) {
        return left.getType() == right.getType()
                && Objects.equals(left.getIdentity(), right.getIdentity())
                && Objects.equals(left.getName(), right.getName())
                && left.getMinValue() == right.getMinValue()
                && left.getMaxValue() == right.getMaxValue();
    }

    private List<MidiDeviceController> controllersOf(String deviceName, Map<String, List<MidiDeviceController>> effectiveControllers, MidiDeviceDefinition device) {
        return effectiveControllers.getOrDefault(deviceName,
                device.getControllers() == null ? List.of() : device.getControllers());
    }

    private Map<String, MidiDeviceDefinition> libraryDevices(MidiDeviceLibrary library) {
        if (library == null || library.getDevices() == null) {
            return Map.of();
        }
        return library.getDevices();
    }

    private List<ModulationParameter> parametersOf(Iterable<MidiDeviceDefinition> devices) {
        List<ModulationParameter> parameters = new ArrayList<>();
        for (MidiDeviceDefinition device : devices) {
            if (device.getControllers() == null) {
                continue;
            }
            for (MidiDeviceController controller : device.getControllers()) {
                if (controller != null) {
                    parameters.add(ModulationParameter.of(device, controller));
                }
            }
        }
        parameters.sort(Comparator.comparing(ModulationParameter::label, String.CASE_INSENSITIVE_ORDER)
                .thenComparing(parameter -> parameter.controller()
                        .getKey()
                        .toString(), String.CASE_INSENSITIVE_ORDER));
        return parameters;
    }

    private void addBindings(List<ModulationBinding> bindings, MidiDeviceDefinition sourceDevice,
                             MidiDeviceDefinition targetDevice, List<MidiControllerMapping> mappings) {
        for (MidiControllerMapping mapping : mappings) {
            bindings.add(new ModulationBinding(
                    new ModulationParameter(sourceDevice.getDeviceName(), mapping.getSrc()),
                    new ModulationParameter(targetDevice.getDeviceName(), mapping.getDst())));
        }
    }

    private MidiDeviceDefinition requireDevice(MidiDeviceLibrary library, Map<String, MidiDeviceDefinition> newDevices, String deviceName) {
        MidiDeviceDefinition created = newDevices.get(deviceName);
        if (created != null) {
            return created;
        }
        return library.getDevice(deviceName)
                .orElseThrow(() -> new MidiConfigError("Device '%s' is not defined".formatted(deviceName)));
    }

    private void validateUniqueNames(MidiDeviceDefinition device) {
        validateUniqueNames(device.getDeviceName(),
                device.getControllers() == null ? List.of() : device.getControllers());
    }

    private void validateUniqueNames(String deviceName, List<MidiDeviceController> controllers) {
        Map<String, Integer> counts = new HashMap<>();
        for (MidiDeviceController controller : controllers) {
            if (controller != null && controller.getName() != null) {
                String key = controller.getName() + "\u0000" + controller.getType();
                counts.merge(key, 1, Integer::sum);
            }
        }
        counts.forEach((key, count) -> {
            if (count > 1) {
                String[] parts = key.split("\u0000", 2);
                throw new MidiConfigError("Device '%s' defines %d %s controllers named '%s'".formatted(
                        deviceName, count, parts[1], parts[0]));
            }
        });
    }

    private MidiDeviceController requireController(MidiDeviceDefinition device,
                                                   List<MidiDeviceController> controllers,
                                                   MidiDeviceController requested) {
        String controllerName = requested == null ? null : requested.getName();
        MidiDeviceController controller = requested == null
                ? null
                : controllers.stream()
                        .filter(candidate -> candidate != null && requested.getKey()
                                .equals(candidate.getKey()))
                        .findFirst()
                        .orElse(null);
        if (controller == null && controllerName != null) {
            List<MidiDeviceController> matches = controllers.stream()
                    .filter(candidate -> candidate != null && Objects.equals(candidate.getName(), controllerName))
                    .toList();
            if (matches.size() == 1) {
                controller = matches.getFirst();
            }
        }
        if (controller == null) {
            throw new MidiConfigError("Controller '%s' is not defined on device '%s'".formatted(controllerName, device.getDeviceName()));
        }
        return controller;
    }

    private MidiDeviceDefinition selectedTargetDevice(ProjectConfiguration cfg, MidiDeviceLibrary library) {
        String targetName = cfg.getSelectedOutput();
        if (targetName == null || targetName.isBlank()) {
            return null;
        }
        return MidiInputs.resolveDevice(library, targetName);
    }

    private List<MatrixPair> activePairs(ProjectConfiguration cfg, MidiDeviceLibrary library, ModulationMatrixKind kind) {
        MidiDeviceDefinition targetDevice = selectedTargetDevice(cfg, library);
        if (targetDevice == null) {
            return List.of();
        }
        if (kind == ModulationMatrixKind.DAW) {
            if (targetDevice.getDawMidiDevice() == null || targetDevice.getDawMidiDevice()
                    .isBlank()) {
                return List.of();
            }
            return library.getDevice(MidiDeviceDefinition.DAW_DEVICE_NAME)
                    .filter(daw -> !daw.getDeviceName()
                            .equals(targetDevice.getDeviceName()))
                    .map(daw -> List.of(new MatrixPair(daw.getDeviceName(), targetDevice.getDeviceName())))
                    .orElse(List.of());
        }
        List<String> selectedInputs = Optional.ofNullable(cfg.getSelectedInputs())
                .orElse(List.of());
        Map<String, MidiDeviceDefinition> sources = new LinkedHashMap<>();
        for (String selectedInput : selectedInputs) {
            MidiDeviceDefinition device = MidiInputs.resolveDevice(library, selectedInput);
            if (device != null && !device.getDeviceName()
                    .equals(targetDevice.getDeviceName())) {
                sources.putIfAbsent(device.getDeviceName(), device);
            }
        }
        return sources.keySet()
                .stream()
                .map(sourceName -> new MatrixPair(sourceName, targetDevice.getDeviceName()))
                .toList();
    }

    private Set<MatrixPair> scopePairs(ModulationMatrixDraft draft) {
        Set<String> sources = scopeDeviceNames(draft.sourceDevices(), draft.sourceParameters(), draft.bindings(), true);
        Set<String> targets = scopeDeviceNames(draft.targetDevices(), draft.targetParameters(), draft.bindings(), false);
        Set<MatrixPair> pairs = new LinkedHashSet<>();
        for (String source : sources) {
            for (String target : targets) {
                if (source != null && target != null && !Objects.equals(source, target)) {
                    pairs.add(new MatrixPair(source, target));
                }
            }
        }
        return pairs;
    }

    private Set<String> scopeDeviceNames(Set<String> explicit, List<ModulationParameter> parameters,
                                         List<ModulationBinding> bindings, boolean sourceSide) {
        if (explicit != null && !explicit.isEmpty()) {
            return explicit;
        }
        Set<String> names = new LinkedHashSet<>();
        if (parameters != null) {
            parameters.stream()
                    .filter(parameter -> parameter != null && parameter.deviceName() != null)
                    .map(ModulationParameter::deviceName)
                    .forEach(names::add);
        }
        if (bindings != null) {
            bindings.stream()
                    .map(binding -> sourceSide ? binding.source() : binding.target())
                    .filter(parameter -> parameter != null && parameter.deviceName() != null)
                    .map(ModulationParameter::deviceName)
                    .forEach(names::add);
        }
        return names;
    }

    private record MatrixPair(String sourceDevice, String targetDevice) {
    }

    private record ModulationMatrixBindingEntry(MidiDeviceController sourceController,
                                                MidiDeviceController targetController) {
    }
}
