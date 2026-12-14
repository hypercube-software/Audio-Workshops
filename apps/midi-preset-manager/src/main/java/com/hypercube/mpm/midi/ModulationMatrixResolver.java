package com.hypercube.mpm.midi;

import com.hypercube.mpm.config.ModulationMatrix;
import com.hypercube.workshop.midiworkshop.api.errors.MidiConfigError;
import com.hypercube.workshop.midiworkshop.api.sysex.library.device.MidiDeviceController;
import com.hypercube.workshop.midiworkshop.api.sysex.library.device.MidiDeviceDefinition;
import lombok.experimental.UtilityClass;
import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Resolve the controller mappings between two devices.
 * <p>An explicit {@link ModulationMatrix} for the source/target pair takes precedence, including
 * when its mapping list is empty (which disables the automatic mapping for that pair). When no
 * matrix is configured, controllers with the same name are paired automatically.</p>
 */
@Slf4j
@UtilityClass
public class ModulationMatrixResolver {

    public static List<MidiControllerMapping> resolve(MidiDeviceDefinition inputDevice,
                                                      MidiDeviceDefinition outputDevice,
                                                      List<ModulationMatrix> matrices) {
        if (inputDevice == null || outputDevice == null) {
            return List.of();
        }
        Optional<ModulationMatrix> configured = Optional.ofNullable(matrices)
                .orElse(List.of())
                .stream()
                .filter(matrix -> inputDevice.getDeviceName()
                        .equals(matrix.getSourceDevice())
                        && outputDevice.getDeviceName()
                        .equals(matrix.getTargetDevice()))
                .findFirst();
        if (configured.isPresent()) {
            return resolveConfigured(inputDevice, outputDevice, configured.get());
        }
        return autoMappings(inputDevice, outputDevice);
    }

    /**
     * Pair controllers sharing the same name. Duplicate controller names inside a device are a
     * configuration error: they are excluded here and reported in the log.
     */
    public static List<MidiControllerMapping> autoMappings(MidiDeviceDefinition inputDevice, MidiDeviceDefinition outputDevice) {
        if (inputDevice == null || outputDevice == null) {
            return List.of();
        }
        Map<String, MidiDeviceController> inputControllers = uniqueControllersByName(inputDevice, false);
        Map<String, MidiDeviceController> outputControllers = uniqueControllersByName(outputDevice, false);
        List<MidiControllerMapping> mappings = new ArrayList<>();
        inputControllers.forEach((name, inputController) -> Optional.ofNullable(outputControllers.get(name))
                .ifPresent(outputController -> mappings.add(new MidiControllerMapping(inputController, outputController))));
        log.info("Autosetup controllers mappings {} ({} cc) => {} ({} cc): {} mappings".formatted(
                inputDevice.getDeviceName(),
                inputDevice.getControllers()
                        .size(),
                outputDevice.getDeviceName(),
                outputDevice.getControllers()
                        .size(),
                mappings.size()));
        return mappings;
    }

    /**
     * Ensure a device does not declare two controllers with the same name.
     */
    public static void validateUniqueControllerNames(MidiDeviceDefinition device) {
        if (device == null) {
            return;
        }
        controllersByName(device).forEach((name, controllers) -> {
            if (controllers.size() > 1) {
                throw new MidiConfigError("Device '%s' defines %d controllers named '%s'".formatted(
                        device.getDeviceName(),
                        controllers.size(),
                        name));
            }
        });
    }

    public static MidiDeviceController findControllerByName(MidiDeviceDefinition device, String name) {
        if (device == null || name == null) {
            return null;
        }
        List<MidiDeviceController> matches = controllersByName(device).get(name);
        if (matches == null) {
            return null;
        }
        if (matches.size() > 1) {
            throw new MidiConfigError("Device '%s' defines %d controllers named '%s'".formatted(
                    device.getDeviceName(),
                    matches.size(),
                    name));
        }
        return matches.getFirst();
    }

    private static List<MidiControllerMapping> resolveConfigured(MidiDeviceDefinition inputDevice,
                                                                  MidiDeviceDefinition outputDevice,
                                                                  ModulationMatrix matrix) {
        Map<String, MidiDeviceController> inputControllers = uniqueControllersByName(inputDevice, true);
        Map<String, MidiDeviceController> outputControllers = uniqueControllersByName(outputDevice, true);
        List<MidiControllerMapping> mappings = new ArrayList<>();
        Set<String> seenSources = new HashSet<>();
        for (Map<String, String> entry : Optional.ofNullable(matrix.getMappings())
                .orElse(List.of())) {
            if (entry == null || entry.size() != 1) {
                throw new MidiConfigError("Modulation matrix %s -> %s expects single source/target entries, got %s".formatted(
                        inputDevice.getDeviceName(),
                        outputDevice.getDeviceName(),
                        entry));
            }
            Map.Entry<String, String> mapping = entry.entrySet()
                    .iterator()
                    .next();
            String sourceName = mapping.getKey();
            String targetName = mapping.getValue();
            if (!seenSources.add(sourceName)) {
                throw new MidiConfigError("Device '%s' maps the controller '%s' more than once towards '%s'".formatted(
                        inputDevice.getDeviceName(),
                        sourceName,
                        outputDevice.getDeviceName()));
            }
            MidiDeviceController source = Optional.ofNullable(inputControllers.get(sourceName))
                    .orElseThrow(() -> new MidiConfigError("Controller '%s' is not defined on device '%s'".formatted(
                            sourceName,
                            inputDevice.getDeviceName())));
            MidiDeviceController target = Optional.ofNullable(outputControllers.get(targetName))
                    .orElseThrow(() -> new MidiConfigError("Controller '%s' is not defined on device '%s'".formatted(
                            targetName,
                            outputDevice.getDeviceName())));
            mappings.add(new MidiControllerMapping(source, target));
        }
        log.info("Configured controller mappings {} => {}: {} mappings",
                inputDevice.getDeviceName(),
                outputDevice.getDeviceName(),
                mappings.size());
        return mappings;
    }

    private static Map<String, MidiDeviceController> uniqueControllersByName(MidiDeviceDefinition device,
                                                                             boolean strict) {
        Map<String, MidiDeviceController> result = new LinkedHashMap<>();
        controllersByName(device).forEach((name, controllers) -> {
            if (controllers.size() > 1) {
                String message = "Device '%s' defines %d controllers named '%s'".formatted(
                        device.getDeviceName(),
                        controllers.size(),
                        name);
                if (strict) {
                    throw new MidiConfigError(message);
                }
                log.error("{}; ignoring the ambiguous name for automatic mapping", message);
            } else {
                result.put(name, controllers.getFirst());
            }
        });
        return result;
    }

    private static Map<String, List<MidiDeviceController>> controllersByName(MidiDeviceDefinition device) {
        Map<String, List<MidiDeviceController>> result = new LinkedHashMap<>();
        if (device == null || device.getControllers() == null) {
            return result;
        }
        for (MidiDeviceController controller : device.getControllers()) {
            if (controller != null && controller.getName() != null) {
                result.computeIfAbsent(controller.getName(), key -> new ArrayList<>())
                        .add(controller);
            }
        }
        return result;
    }
}
