package com.hypercube.mpm.midi;

import com.hypercube.mpm.config.ModulationMatrix;
import com.hypercube.workshop.midiworkshop.api.errors.MidiConfigError;
import com.hypercube.workshop.midiworkshop.api.sysex.library.device.ControllerKey;
import com.hypercube.workshop.midiworkshop.api.sysex.library.device.ControllerValueType;
import com.hypercube.workshop.midiworkshop.api.sysex.library.device.MidiDeviceController;
import com.hypercube.workshop.midiworkshop.api.sysex.library.device.MidiDeviceDefinition;
import lombok.experimental.UtilityClass;
import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Resolve the controller mappings between two devices.
 * <p>An explicit {@link ModulationMatrix} for the source/target pair takes precedence, including
 * when its mapping list is empty (which disables the automatic mapping for that pair). A source
 * controller may map to several target parameters (1 to N). When no matrix is configured,
 * controllers with the same name are paired automatically.</p>
 * <p>Two controllers of a device may share the same display name when their MIDI type differs
 * (for instance a standard CC and a SYSEX parameter both named {@code Filter Cutoff}). Identity
 * checks and mapping resolution therefore also consider the {@link ControllerValueType}. When an
 * explicit mapping is ambiguous, its controller name may carry a type suffix such as
 * {@code Filter Cutoff [SYSEX]}.</p>
 */
@Slf4j
@UtilityClass
public class ModulationMatrixResolver {
    private static final Pattern TYPE_QUALIFIED_NAME = Pattern.compile("^(.*?)\\s+\\[([A-Z0-9_]+)]$");
    private static final Map<String, String> LEGACY_NAMES = Map.ofEntries(
            Map.entry("filter freq", "Filter Cutoff"),
            Map.entry("filter res", "Filter Resonance"),
            Map.entry("harmonic content", "Filter Resonance"),
            Map.entry("brightness", "Filter Cutoff"),
            Map.entry("frequency cutoff", "Filter Cutoff"),
            Map.entry("resonance", "Filter Resonance"));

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
     * Pair controllers sharing the same name. When a device declares several controllers with the
     * same name but different types, the type is used to disambiguate the pair. Duplicate names
     * with the same type are a configuration error: they are excluded here and reported in the
     * log.
     */
    public static List<MidiControllerMapping> autoMappings(MidiDeviceDefinition inputDevice, MidiDeviceDefinition outputDevice) {
        if (inputDevice == null || outputDevice == null) {
            return List.of();
        }
        Map<String, List<MidiDeviceController>> outputByName = controllersByName(outputDevice);
        List<MidiControllerMapping> mappings = new ArrayList<>();
        for (MidiDeviceController source : validControllers(inputDevice)) {
            List<MidiDeviceController> candidates = candidatesByName(outputByName, source.getName());
            candidates = candidates.stream()
                    .filter(candidate -> isNameTypeUnique(outputDevice, candidate))
                    .toList();
            if (candidates.isEmpty()) {
                continue;
            }
            MidiDeviceController target = selectBestTarget(source, candidates);
            if (target == null) {
                log.warn("Ambiguous automatic controller mapping {} => {} for '{}' ({} candidates)",
                        inputDevice.getDeviceName(), outputDevice.getDeviceName(),
                        source.getName(), candidates.size());
                continue;
            }
            mappings.add(new MidiControllerMapping(source, target));
        }
        log.info("Autosetup controllers mappings {} ({} cc) => {} ({} cc): {} mappings".formatted(
                inputDevice.getDeviceName(),
                inputDevice.getControllers() == null ? 0 : inputDevice.getControllers()
                        .size(),
                outputDevice.getDeviceName(),
                outputDevice.getControllers() == null ? 0 : outputDevice.getControllers()
                        .size(),
                mappings.size()));
        return mappings;
    }

    /**
     * Ensure a device does not declare two controllers with the same name and the same MIDI type.
     * The same display name is allowed for different types (for instance a CC and a SYSEX
     * parameter).
     */
    public static void validateUniqueControllerNames(MidiDeviceDefinition device) {
        if (device == null) {
            return;
        }
        controllersByName(device).forEach((name, controllers) -> {
            Map<ControllerValueType, Integer> counts = new HashMap<>();
            controllers.forEach(controller -> counts.merge(controller.getType(), 1, Integer::sum));
            counts.forEach((type, count) -> {
                if (count > 1) {
                    throw new MidiConfigError("Device '%s' defines %d %s controllers named '%s'".formatted(
                            device.getDeviceName(),
                            count,
                            type,
                            name));
                }
            });
        });
    }

    public static MidiDeviceController findControllerByName(MidiDeviceDefinition device, String name) {
        if (device == null || name == null) {
            return null;
        }
        List<MidiDeviceController> matches = controllersByName(device).get(name);
        if (matches == null || matches.isEmpty()) {
            return null;
        }
        if (matches.size() > 1) {
            long distinctTypes = matches.stream()
                    .map(MidiDeviceController::getType)
                    .distinct()
                    .count();
            if (distinctTypes == 1) {
                throw new MidiConfigError("Device '%s' defines %d %s controllers named '%s'".formatted(
                        device.getDeviceName(),
                        matches.size(),
                        matches.getFirst()
                                .getType(),
                        name));
            }
            log.warn("Device '{}' defines several controllers named '{}' with different types; returning the first one",
                    device.getDeviceName(), name);
        }
        return matches.getFirst();
    }

    public static MidiDeviceController findControllerByName(MidiDeviceDefinition device, String name, ControllerValueType type) {
        if (device == null || name == null || type == null) {
            return null;
        }
        List<MidiDeviceController> matches = controllersByName(device).get(name);
        if (matches == null) {
            return null;
        }
        List<MidiDeviceController> typed = matches.stream()
                .filter(controller -> controller.getType() == type)
                .toList();
        if (typed.size() > 1) {
            throw new MidiConfigError("Device '%s' defines %d %s controllers named '%s'".formatted(
                    device.getDeviceName(),
                    typed.size(),
                    type,
                    name));
        }
        return typed.isEmpty() ? null : typed.getFirst();
    }

    private static List<MidiControllerMapping> resolveConfigured(MidiDeviceDefinition inputDevice,
                                                                  MidiDeviceDefinition outputDevice,
                                                                  ModulationMatrix matrix) {
        validateUniqueControllerNames(inputDevice);
        validateUniqueControllerNames(outputDevice);
        List<MidiControllerMapping> mappings = new ArrayList<>();
        Set<String> seenMappings = new HashSet<>();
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
            List<MidiDeviceController> sources = resolveCandidates(inputDevice, sourceName);
            if (sources.isEmpty()) {
                log.warn("Ignoring modulation matrix mapping {} -> {}: source controller '{}' is not defined on device '{}'",
                        inputDevice.getDeviceName(), outputDevice.getDeviceName(), sourceName, inputDevice.getDeviceName());
                continue;
            }
            List<MidiDeviceController> targets = resolveCandidates(outputDevice, targetName);
            if (targets.isEmpty()) {
                log.warn("Ignoring modulation matrix mapping {} -> {}: target controller '{}' is not defined on device '{}'",
                        inputDevice.getDeviceName(), outputDevice.getDeviceName(), targetName, outputDevice.getDeviceName());
                continue;
            }
            MidiDeviceController source = null;
            MidiDeviceController target = null;
            if (sources.size() == 1 && targets.size() == 1) {
                source = sources.getFirst();
                target = targets.getFirst();
            } else {
                List<MidiDeviceController[]> bestPairs = bestPairs(sources, targets);
                if (bestPairs.size() == 1) {
                    source = bestPairs.getFirst()[0];
                    target = bestPairs.getFirst()[1];
                }
            }
            if (source == null || target == null) {
                log.warn("Ignoring ambiguous modulation matrix mapping {} -> {}: {} -> {}",
                        inputDevice.getDeviceName(), outputDevice.getDeviceName(), sourceName, targetName);
                continue;
            }
            // A source controller may drive several target parameters (1 to N), but an exact
            // source/target pair must not be duplicated.
            if (!seenMappings.add(source.getKey() + "\u0000" + target.getKey())) {
                log.warn("Ignoring duplicate modulation matrix mapping {} -> {} ({} -> {})",
                        inputDevice.getDeviceName(), outputDevice.getDeviceName(),
                        source.getName(), target.getName());
                continue;
            }
            mappings.add(new MidiControllerMapping(source, target));
        }
        log.info("Configured controller mappings {} => {}: {} mappings",
                inputDevice.getDeviceName(),
                outputDevice.getDeviceName(),
                mappings.size());
        return mappings;
    }

    private static MidiDeviceController selectBestTarget(MidiDeviceController source,
                                                         List<MidiDeviceController> candidates) {
        if (candidates.size() == 1) {
            return candidates.getFirst();
        }
        int bestScore = -1;
        List<MidiDeviceController> best = new ArrayList<>();
        for (MidiDeviceController candidate : candidates) {
            int score = typeMatchScore(source.getType(), candidate.getType());
            if (score > bestScore) {
                bestScore = score;
                best.clear();
                best.add(candidate);
            } else if (score == bestScore) {
                best.add(candidate);
            }
        }
        return bestScore > 0 && best.size() == 1 ? best.getFirst() : null;
    }

    private static List<MidiDeviceController[]> bestPairs(List<MidiDeviceController> sources,
                                                          List<MidiDeviceController> targets) {
        int bestScore = -1;
        List<MidiDeviceController[]> best = new ArrayList<>();
        for (MidiDeviceController source : sources) {
            for (MidiDeviceController target : targets) {
                int score = typeMatchScore(source.getType(), target.getType());
                if (score > bestScore) {
                    bestScore = score;
                    best.clear();
                    best.add(new MidiDeviceController[]{source, target});
                } else if (score == bestScore) {
                    best.add(new MidiDeviceController[]{source, target});
                }
            }
        }
        return bestScore > 0 ? best : List.of();
    }

    private static int typeMatchScore(ControllerValueType left, ControllerValueType right) {
        if (left == right) {
            return 3;
        }
        return typeFamily(left).equals(typeFamily(right)) ? 2 : 0;
    }

    private static String typeFamily(ControllerValueType type) {
        return switch (type) {
            case CC, CC_MSB_LSB -> "CC";
            case NRPN_MSB, NRPN_LSB, NRPN_MSB_LSB -> "NRPN";
            case RPN_MSB, RPN_LSB, RPN_MSB_LSB -> "RPN";
            case SYSEX -> "SYSEX";
        };
    }

    private static List<MidiDeviceController> resolveCandidates(MidiDeviceDefinition device, String mappingName) {
        if (device == null || mappingName == null || mappingName.isBlank()) {
            return List.of();
        }
        Map<String, List<MidiDeviceController>> byName = controllersByName(device);
        String trimmed = mappingName.trim();
        List<MidiDeviceController> exact = byName.get(trimmed);
        if (exact != null && !exact.isEmpty()) {
            return List.copyOf(exact);
        }
        Matcher typedMatcher = TYPE_QUALIFIED_NAME.matcher(trimmed);
        if (typedMatcher.matches()) {
            String baseName = typedMatcher.group(1)
                    .trim();
            ControllerValueType type = parseType(typedMatcher.group(2));
            if (type != null) {
                List<MidiDeviceController> typed = candidatesByName(byName, baseName).stream()
                        .filter(controller -> controller.getType() == type)
                        .toList();
                if (!typed.isEmpty()) {
                    return typed;
                }
            }
        }
        List<MidiDeviceController> aliased = candidatesByName(byName, trimmed);
        if (!aliased.isEmpty()) {
            return aliased;
        }
        MidiDeviceController legacy = resolveLegacyIdentity(device, trimmed);
        return legacy == null ? List.of() : List.of(legacy);
    }

    private static List<MidiDeviceController> candidatesByName(Map<String, List<MidiDeviceController>> byName,
                                                               String name) {
        if (name == null) {
            return List.of();
        }
        List<MidiDeviceController> matches = byName.get(name);
        if (matches != null && !matches.isEmpty()) {
            return List.copyOf(matches);
        }
        String canonical = legacyCanonicalName(name);
        if (canonical != null && !canonical.equals(name)) {
            matches = byName.get(canonical);
            if (matches != null && !matches.isEmpty()) {
                return List.copyOf(matches);
            }
        }
        return List.of();
    }

    private static ControllerValueType parseType(String value) {
        try {
            return ControllerValueType.valueOf(value.trim()
                    .toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private static String legacyCanonicalName(String name) {
        if (name == null) {
            return null;
        }
        return LEGACY_NAMES.get(name.trim()
                .toLowerCase(Locale.ROOT));
    }

    /**
     * Resolve a mapping saved with a former auto-generated controller name (for instance
     * {@code CC 0x14}) to the controller sharing the same MIDI identity after the user renamed it.
     */
    private static MidiDeviceController resolveLegacyIdentity(MidiDeviceDefinition device, String name) {
        if (device == null || name == null) {
            return null;
        }
        Matcher ccMatcher = Pattern.compile("^CC\\s+0x([0-9A-Fa-f]{1,2})$", Pattern.CASE_INSENSITIVE)
                .matcher(name.trim());
        Matcher nrpnMatcher = Pattern.compile("^NRPN\\s+0x([0-9A-Fa-f]{1,4})$", Pattern.CASE_INSENSITIVE)
                .matcher(name.trim());
        Matcher rpnMatcher = Pattern.compile("^RPN\\s+0x([0-9A-Fa-f]{1,4})$", Pattern.CASE_INSENSITIVE)
                .matcher(name.trim());
        List<ControllerValueType> candidateTypes = new ArrayList<>();
        String identity;
        if (ccMatcher.matches()) {
            candidateTypes.add(ControllerValueType.CC);
            identity = ccMatcher.group(1)
                    .toUpperCase(Locale.ROOT);
        } else if (nrpnMatcher.matches() || rpnMatcher.matches()) {
            boolean rpn = rpnMatcher.matches();
            String hex = rpn ? rpnMatcher.group(1) : nrpnMatcher.group(1);
            int paramId = Integer.parseInt(hex, 16);
            if (hex.length() > 2) {
                candidateTypes.add(rpn ? ControllerValueType.RPN_MSB_LSB : ControllerValueType.NRPN_MSB_LSB);
            } else {
                candidateTypes.add(rpn ? ControllerValueType.RPN_MSB : ControllerValueType.NRPN_MSB);
                candidateTypes.add(rpn ? ControllerValueType.RPN_LSB : ControllerValueType.NRPN_LSB);
            }
            identity = Integer.toHexString(paramId)
                    .toUpperCase(Locale.ROOT);
        } else {
            return null;
        }
        if (device.getControllers() == null) {
            return null;
        }
        for (ControllerValueType type : candidateTypes) {
            ControllerKey targetKey = new ControllerKey(type, identity);
            List<MidiDeviceController> matches = device.getControllers()
                    .stream()
                    .filter(candidate -> candidate != null && targetKey.equals(candidate.getKey()))
                    .toList();
            if (matches.size() == 1) {
                return matches.getFirst();
            }
        }
        return null;
    }

    private static List<MidiDeviceController> validControllers(MidiDeviceDefinition device) {
        if (device == null || device.getControllers() == null) {
            return List.of();
        }
        List<MidiDeviceController> result = new ArrayList<>();
        for (MidiDeviceController controller : device.getControllers()) {
            if (controller == null || controller.getName() == null) {
                continue;
            }
            if (isNameTypeUnique(device, controller)) {
                result.add(controller);
            } else {
                log.error("Device '{}' defines several {} controllers named '{}'; ignoring the ambiguous name for automatic mapping",
                        device.getDeviceName(), controller.getType(), controller.getName());
            }
        }
        return result;
    }

    private static boolean isNameTypeUnique(MidiDeviceDefinition device, MidiDeviceController controller) {
        if (device == null || device.getControllers() == null || controller == null) {
            return false;
        }
        long count = device.getControllers()
                .stream()
                .filter(candidate -> candidate != null
                        && Objects.equals(candidate.getName(), controller.getName())
                        && candidate.getType() == controller.getType())
                .count();
        return count == 1;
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
