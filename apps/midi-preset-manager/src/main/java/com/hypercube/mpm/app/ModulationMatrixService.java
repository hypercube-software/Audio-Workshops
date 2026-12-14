package com.hypercube.mpm.app;

import com.hypercube.mpm.config.ConfigurationService;
import com.hypercube.mpm.config.ModulationMatrix;
import com.hypercube.mpm.config.ProjectConfiguration;
import com.hypercube.mpm.midi.MidiControllerMapping;
import com.hypercube.mpm.midi.MidiRouter;
import com.hypercube.mpm.midi.ModulationBinding;
import com.hypercube.mpm.midi.ModulationMatrixDraft;
import com.hypercube.mpm.midi.ModulationMatrixResolver;
import com.hypercube.mpm.midi.ModulationParameter;
import com.hypercube.workshop.midiworkshop.api.errors.MidiConfigError;
import com.hypercube.workshop.midiworkshop.api.sysex.library.MidiDeviceLibrary;
import com.hypercube.workshop.midiworkshop.api.sysex.library.device.MidiDeviceController;
import com.hypercube.workshop.midiworkshop.api.sysex.library.device.MidiDeviceDefinition;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Load and save the modulation matrices and refresh the live MIDI transformers.
 * <p>The JavaFX dialog works on its own observable ViewModel and only exchanges plain
 * {@link ModulationMatrixDraft} data with this service. The draft lists every controller of the
 * library on both sides; configured matrices are loaded for every device pair and the automatic
 * mapping of the active routing is shown as a fallback.</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ModulationMatrixService {
    private final ConfigurationService configurationService;
    private final MidiRouter midiRouter;

    /**
     * Build the draft shown by the modulation matrix dialog from the device library, the
     * configuration and the active routing.
     */
    public ModulationMatrixDraft loadDraft() {
        ProjectConfiguration cfg = configurationService.getProjectConfiguration();
        MidiDeviceLibrary library = cfg.getMidiDeviceLibrary();
        List<MidiDeviceDefinition> devices = library.getDevices()
                .values()
                .stream()
                .filter(device -> device.getControllers() != null && !device.getControllers()
                        .isEmpty())
                .sorted(Comparator.comparing(MidiDeviceDefinition::getDeviceName, String.CASE_INSENSITIVE_ORDER))
                .toList();
        devices.forEach(ModulationMatrixResolver::validateUniqueControllerNames);

        List<ModulationParameter> parameters = devices.stream()
                .flatMap(device -> device.getControllers()
                        .stream()
                        .map(controller -> ModulationParameter.of(device, controller)))
                .sorted(Comparator.comparing(ModulationParameter::label, String.CASE_INSENSITIVE_ORDER))
                .toList();

        List<ModulationMatrix> matrices = Optional.ofNullable(cfg.getModulationMatrices())
                .orElse(List.of());
        Set<MatrixPair> configuredPairs = new LinkedHashSet<>();
        List<ModulationBinding> bindings = new ArrayList<>();
        for (ModulationMatrix matrix : matrices) {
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

        for (MatrixPair activePair : activePairs(cfg, library)) {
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
        return new ModulationMatrixDraft(parameters, parameters, bindings);
    }

    /**
     * Persist the edited draft into the project configuration and refresh the active transformers.
     */
    public synchronized void save(ModulationMatrixDraft draft) {
        if (draft == null) {
            throw new MidiConfigError("No modulation matrix to save");
        }
        ProjectConfiguration cfg = configurationService.getProjectConfiguration();
        MidiDeviceLibrary library = cfg.getMidiDeviceLibrary();
        List<ModulationMatrix> previous = new ArrayList<>(Optional.ofNullable(cfg.getModulationMatrices())
                .orElse(List.of()));

        Map<MatrixPair, List<ModulationMatrixBindingEntry>> entriesByPair = new LinkedHashMap<>();
        for (ModulationMatrix matrix : previous) {
            if (library.getDevice(matrix.getSourceDevice())
                    .isPresent()
                    && library.getDevice(matrix.getTargetDevice())
                            .isPresent()) {
                entriesByPair.putIfAbsent(new MatrixPair(matrix.getSourceDevice(), matrix.getTargetDevice()), new ArrayList<>());
            }
        }
        for (MatrixPair activePair : activePairs(cfg, library)) {
            entriesByPair.putIfAbsent(activePair, new ArrayList<>());
        }

        Map<String, MidiDeviceDefinition> validatedDevices = new LinkedHashMap<>();
        Set<String> seenSourcesPerPair = new HashSet<>();
        for (ModulationBinding binding : draft.bindings()) {
            ModulationParameter source = binding.source();
            ModulationParameter target = binding.target();
            if (source == null || target == null || source.controller() == null || target.controller() == null) {
                throw new MidiConfigError("Invalid empty modulation binding");
            }
            MidiDeviceDefinition sourceDevice = requireDevice(library, source.deviceName());
            MidiDeviceDefinition targetDevice = requireDevice(library, target.deviceName());
            validateDevice(sourceDevice, validatedDevices);
            validateDevice(targetDevice, validatedDevices);
            MidiDeviceController sourceController = requireController(sourceDevice, source.controller()
                    .getName());
            MidiDeviceController targetController = requireController(targetDevice, target.controller()
                    .getName());
            MatrixPair pair = new MatrixPair(sourceDevice.getDeviceName(), targetDevice.getDeviceName());
            String sourceKey = pair.sourceDevice() + "\u0000" + pair.targetDevice() + "\u0000" + sourceController.getName();
            if (!seenSourcesPerPair.add(sourceKey)) {
                throw new MidiConfigError("Source controller '%s' is mapped more than once to device '%s'".formatted(
                        source.label(),
                        targetDevice.getDeviceName()));
            }
            entriesByPair.computeIfAbsent(pair, key -> new ArrayList<>())
                    .add(new ModulationMatrixBindingEntry(sourceController, targetController));
        }

        List<ModulationMatrix> updated = new ArrayList<>();
        for (ModulationMatrix matrix : previous) {
            MatrixPair pair = new MatrixPair(matrix.getSourceDevice(), matrix.getTargetDevice());
            if (!entriesByPair.containsKey(pair)) {
                updated.add(matrix);
            }
        }
        List<Map.Entry<MatrixPair, List<ModulationMatrixBindingEntry>>> sortedEntries = new ArrayList<>(entriesByPair.entrySet());
        sortedEntries.sort(Comparator.comparing((Map.Entry<MatrixPair, List<ModulationMatrixBindingEntry>> entry) -> entry.getKey()
                        .sourceDevice(), String.CASE_INSENSITIVE_ORDER)
                .thenComparing(entry -> entry.getKey()
                        .targetDevice(), String.CASE_INSENSITIVE_ORDER));
        for (Map.Entry<MatrixPair, List<ModulationMatrixBindingEntry>> entry : sortedEntries) {
            List<Map<String, String>> mappings = entry.getValue()
                    .stream()
                    .sorted(Comparator.comparing((ModulationMatrixBindingEntry bindingEntry) -> bindingEntry.sourceController()
                            .getName(), String.CASE_INSENSITIVE_ORDER))
                    .map(bindingEntry -> {
                        Map<String, String> mapping = new LinkedHashMap<>();
                        mapping.put(bindingEntry.sourceController()
                                .getName(), bindingEntry.targetController()
                                .getName());
                        return mapping;
                    })
                    .toList();
            updated.add(new ModulationMatrix(entry.getKey()
                    .sourceDevice(), entry.getKey()
                    .targetDevice(), mappings));
        }

        cfg.setModulationMatrices(updated);
        try {
            configurationService.saveConfig();
        } catch (RuntimeException e) {
            cfg.setModulationMatrices(previous);
            throw e;
        }
        log.info("Saved modulation matrices ({} pair(s), {} binding(s))",
                entriesByPair.size(),
                draft.bindings()
                        .size());
        midiRouter.refreshModulationMatrices();
    }

    private void addBindings(List<ModulationBinding> bindings, MidiDeviceDefinition sourceDevice,
                             MidiDeviceDefinition targetDevice, List<MidiControllerMapping> mappings) {
        for (MidiControllerMapping mapping : mappings) {
            bindings.add(new ModulationBinding(
                    new ModulationParameter(sourceDevice.getDeviceName(), mapping.getSrc()),
                    new ModulationParameter(targetDevice.getDeviceName(), mapping.getDst())));
        }
    }

    private MidiDeviceDefinition requireDevice(MidiDeviceLibrary library, String deviceName) {
        return library.getDevice(deviceName)
                .orElseThrow(() -> new MidiConfigError("Device '%s' is not defined".formatted(deviceName)));
    }

    private void validateDevice(MidiDeviceDefinition device, Map<String, MidiDeviceDefinition> validatedDevices) {
        if (validatedDevices.putIfAbsent(device.getDeviceName(), device) == null) {
            ModulationMatrixResolver.validateUniqueControllerNames(device);
        }
    }

    private MidiDeviceController requireController(MidiDeviceDefinition device, String controllerName) {
        MidiDeviceController controller = ModulationMatrixResolver.findControllerByName(device, controllerName);
        if (controller == null) {
            throw new MidiConfigError("Controller '%s' is not defined on device '%s'".formatted(controllerName, device.getDeviceName()));
        }
        return controller;
    }

    private List<MatrixPair> activePairs(ProjectConfiguration cfg, MidiDeviceLibrary library) {
        String targetName = cfg.getSelectedOutput();
        MidiDeviceDefinition targetDevice = targetName == null
                ? null
                : library.getDevice(targetName)
                .orElse(null);
        if (targetDevice == null) {
            return List.of();
        }
        List<String> selectedInputs = Optional.ofNullable(cfg.getSelectedInputs())
                .orElse(List.of());
        Map<String, MidiDeviceDefinition> sources = new LinkedHashMap<>();
        for (String selectedInput : selectedInputs) {
            MidiDeviceDefinition device = resolveDevice(library, selectedInput);
            if (device != null) {
                sources.putIfAbsent(device.getDeviceName(), device);
            }
        }
        if (targetDevice.getDawMidiDevice() != null) {
            library.getDevice(MidiDeviceDefinition.DAW_DEVICE_NAME)
                    .ifPresent(daw -> sources.putIfAbsent(daw.getDeviceName(), daw));
        }
        return sources.keySet()
                .stream()
                .map(sourceName -> new MatrixPair(sourceName, targetDevice.getDeviceName()))
                .toList();
    }

    private MidiDeviceDefinition resolveDevice(MidiDeviceLibrary library, String name) {
        if (name == null || name.isBlank()) {
            return null;
        }
        return library.getDevice(name)
                .orElseGet(() -> library.getDevices()
                        .values()
                        .stream()
                        .filter(device -> name.equals(device.getInputMidiDevice()))
                        .findFirst()
                        .orElse(null));
    }

    private record MatrixPair(String sourceDevice, String targetDevice) {
    }

    private record ModulationMatrixBindingEntry(MidiDeviceController sourceController,
                                                MidiDeviceController targetController) {
    }
}
