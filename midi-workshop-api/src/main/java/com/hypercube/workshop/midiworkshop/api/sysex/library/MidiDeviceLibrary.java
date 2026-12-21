package com.hypercube.workshop.midiworkshop.api.sysex.library;

import tools.jackson.databind.MapperFeature;
import tools.jackson.databind.module.SimpleModule;
import tools.jackson.dataformat.yaml.YAMLMapper;
import com.hypercube.workshop.midiworkshop.api.errors.MidiConfigError;
import com.hypercube.workshop.midiworkshop.api.midi.firewall.MidiFirewall;
import com.hypercube.workshop.midiworkshop.api.midi.firewall.MidiFirewallRule;
import com.hypercube.workshop.midiworkshop.api.ports.remote.client.NetworkClientCredentials;
import com.hypercube.workshop.midiworkshop.api.ports.remote.client.NetworkMidiOutPort;
import com.hypercube.workshop.midiworkshop.api.presets.MidiBankFormat;
import com.hypercube.workshop.midiworkshop.api.presets.MidiPresetCategory;
import com.hypercube.workshop.midiworkshop.api.presets.MidiPresetCategoryType;
import com.hypercube.workshop.midiworkshop.api.presets.MidiPresetDomain;
import com.hypercube.workshop.midiworkshop.api.sysex.library.device.*;
import com.hypercube.workshop.midiworkshop.api.sysex.library.io.MidiDeviceRequester;
import com.hypercube.workshop.midiworkshop.api.sysex.library.io.request.MidiRequest;
import com.hypercube.workshop.midiworkshop.api.sysex.macro.CommandCall;
import com.hypercube.workshop.midiworkshop.api.sysex.macro.CommandMacro;
import com.hypercube.workshop.midiworkshop.api.sysex.util.SysExTemplate;
import com.hypercube.workshop.midiworkshop.api.sysex.yaml.deserializer.*;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * The Midi devices library store all known settings for a given device. This make project settings small and not redundant
 * <lu>
 * <li>By default, it is located in the same folder as the JAR or the EXE</li>
 * <li>You can override this using the environment variable MDL_FOLDER</li>
 * <li>An application can also load it from an explicit folder with {@link #loadLibrary(File)}, as MPM
 * does with its writable copy in the user data folder</li>
 * </lu>
 */
@Service
@Slf4j
@RequiredArgsConstructor
public class MidiDeviceLibrary {
    public static final String DEVICES_LIBRARY_FOLDER = "/devices-library/";
    public static final String ENV_MDL_FOLDER = "MDL_FOLDER";
    public static final String SPECIAL_MIDI_DEVICE_DAW = "DAW";
    private static final Pattern REGEXP_HEXA_NUMBER = Pattern.compile("(0x|\\$)?(?<value>[0-9A-F]+)");
    private final MidiDeviceRequester midiDeviceRequester;
    @Getter
    private final Map<String, MidiDeviceDefinition> devices = new HashMap<>();
    private final Map<Long, MidiDeviceDefinition> devicesPerNetworkId = new ConcurrentHashMap<>();
    @Getter
    private boolean loaded;
    /**
     * Folder the library was last loaded from. Used to write new user device definitions.
     */
    @Getter
    private File libraryFolder;

    /**
     * Custom patches are *.syx files in the custom bank folder
     */
    private static void collectCustomBankPatches(MidiDeviceDefinition device, Path bankPath, MidiDeviceBank bank) {
        try (Stream<Path> sysexFiles = Files.list(bankPath)) {
            sysexFiles
                    .filter(p -> p.getFileName()
                            .toString()
                            .endsWith(".syx"))
                    .forEach(patchPath -> {
                        String patchName = patchPath.getFileName()
                                .toString()
                                .replace(".syx", "");
                        String presetName = "@" + patchPath.getFileName()
                                .toString();
                        MidiDevicePreset preset = MidiDevicePreset.of(patchPath.toFile(), device.getPresetFormat(), presetName);
                        if (!bank.getPresets()
                                .contains(preset)) {
                            bank.getPresets()
                                    .add(preset);
                        }
                    });
            // remove non-existent custom patches
            List<MidiDevicePreset> toDelete = bank.getPresets()
                    .stream()
                    .filter(p -> {
                        Path patchPath = bankPath.resolve(p.filename());
                        return !patchPath.toFile()
                                .exists();
                    })
                    .toList();
            bank.getPresets()
                    .removeAll(toDelete);
        } catch (IOException e) {
            log.warn("Unable to read bank folder: {}", bankPath.toString(), e);
        }
    }

    public void load(File applicationFolder) {
        File libraryFolder = Optional.ofNullable(System.getenv(ENV_MDL_FOLDER))
                .map(File::new)
                .orElse(new File(applicationFolder.getAbsolutePath(), DEVICES_LIBRARY_FOLDER));
        loadLibrary(libraryFolder);
    }

    /**
     * Load the library from an explicit folder, ignoring the application folder resolution.
     * <p>MPM uses it to point to the writable copy of the library stored in the user data folder.</p>
     *
     * @param libraryFolder folder containing the device definitions
     */
    public void loadLibrary(File libraryFolder) {
        this.libraryFolder = libraryFolder;
        devices.clear();
        devicesPerNetworkId.clear();
        NetworkClientCredentials.clear();
        if (libraryFolder.exists()) {
            log.info("Loading midi devices library from {}...", libraryFolder.toString());
            List<File> orderedDefinitions;
            try (Stream<File> midiDeviceDefinitionStream = Files.walk(libraryFolder.toPath())
                    .filter(p -> p.getFileName()
                            .toString()
                            .endsWith(".yml") || p.getFileName()
                            .toString()
                            .endsWith(".yaml"))
                    .filter(p -> !p.getFileName()
                            .toString()
                            .equals("Template.yml"))
                    .sorted(Comparator.comparing(Path::getFileName)
                            .reversed())
                    .map(Path::toFile)) {
                orderedDefinitions = midiDeviceDefinitionStream.toList();
            } catch (IOException e) {
                throw new MidiConfigError("Unable to read library folder:" + libraryFolder.toString());
            }
            loadDefinitions(orderedDefinitions);
            log.info("{} devices defined: {}", devices.size(), getDevicesNames());
            loaded = true;
            setControllerSysExTemplate();
        } else {
            throw new MidiConfigError("The library path does not exists: " + libraryFolder.getAbsolutePath());
        }
    }

    /**
     * Parse the definitions and register them in the folder order.
     *
     * <p>The library is split in two groups, because a {@code -presets} or a {@code -user} file
     * extends the definition of its device and reads it while it is parsed:</p>
     * <ol>
     *     <li>the main definitions are parsed in parallel and registered, in the folder order;</li>
     *     <li>the preset and user files are parsed in parallel against the registered definitions,
     *     then merged in the same folder order.</li>
     * </ol>
     *
     * <p>Parsing dominates the loading time: a complete library is about one megabyte of YAML in
     * sixty files, and every file needs its own mapper because the deserializers are bound to the
     * definition file. The files are independent, so the parallel streams make the library load
     * several times faster. No merge happens while a file is parsed, so a parallel preset file
     * never observes a half-merged device.</p>
     *
     * @param orderedDefinitions the definition files, sorted by the library order
     */
    private void loadDefinitions(List<File> orderedDefinitions) {
        List<File> mainFiles = orderedDefinitions.stream()
                .filter(file -> !extendsDeviceDefinition(file))
                .toList();
        List<File> dependentFiles = orderedDefinitions.stream()
                .filter(this::extendsDeviceDefinition)
                .toList();

        // A main definition is self-contained: an empty map makes the preset deserializer resolve
        // the inline presets against the definition being parsed.
        List<MidiDeviceDefinition> parsedDefinitions = new ArrayList<>(mainFiles.parallelStream()
                .map(file -> loadMidiDeviceDefinition(Map.of(), file))
                .flatMap(Optional::stream)
                .toList());
        parsedDefinitions.forEach(this::registerDefinition);

        Map<String, MidiDeviceDefinition> mainDefinitions = Collections.unmodifiableMap(devices);
        parsedDefinitions = dependentFiles.parallelStream()
                .map(file -> loadMidiDeviceDefinition(mainDefinitions, file))
                .flatMap(Optional::stream)
                .toList();
        parsedDefinitions.forEach(this::registerDefinition);
    }

    /**
     * @return true when the file extends the definition of another device instead of defining one:
     * its presets or its user settings are merged into the main definition
     */
    private boolean extendsDeviceDefinition(File file) {
        String fileName = file.getName()
                .toLowerCase(Locale.ROOT);
        return fileName.endsWith("-presets.yml") || fileName.endsWith("-presets.yaml")
                || fileName.endsWith("-user.yml") || fileName.endsWith("-user.yaml");
    }

    /**
     * Register a definition created or modified by the application (for instance a device built
     * from a raw MIDI input port during MIDI learn).
     */
    public void addOrMergeDefinition(MidiDeviceDefinition definition) {
        registerDefinition(definition);
    }

    /**
     * Merge a parsed definition into the library, or add it when the device is unknown.
     */
    private void registerDefinition(MidiDeviceDefinition definition) {
        if (!checkDefinitionFilename(definition)) {
            return;
        }
        MidiDeviceDefinition existing = devices.get(definition.getDeviceName());
        MidiDeviceDefinition device = existing == null ? definition : mergeDevices(existing, definition);
        sanityCheck(device).ifPresent(checkedDefinition -> {
            devices.put(checkedDefinition.getDeviceName(), checkedDefinition);
            registerRemoteCredentials(checkedDefinition);
        });
    }

    public void collectCustomBanksAndPatches(MidiDeviceDefinition device) {
        File root = new File(device.getDefinitionFile()
                .getParentFile(), device.getDeviceName());
        if (root.exists() && root.isDirectory()) {
            try (Stream<Path> modePaths = Files.list(root.toPath())) { // List mode directories
                modePaths
                        .filter(Files::isDirectory) // Only process directories (modes)
                        .forEach(modePath -> {
                            String modeName = modePath.getFileName()
                                    .toString();
                            MidiDeviceMode mode = getOrCreateMode(device, modeName);
                            collectModeBanks(device, modePath, mode);
                        });
            } catch (IOException e) {
                throw new MidiConfigError("Unable to read custom banks root folder:" + root.toString(), e);
            }
        }
    }

    public Optional<MidiDeviceDefinition> getDevice(String deviceName) {
        checkLoaded();
        return Optional.ofNullable(devices.get(deviceName));
    }

    public Optional<MidiDeviceDefinition> getDeviceFromMidiPort(String midiPort) {
        checkLoaded();
        return devices.values()
                .stream()
                .filter(def -> midiPort
                        .equals(def.getOutputMidiDevice()) || midiPort
                        .equals(def.getInputMidiDevice()))
                .findFirst();
    }

    public MidiDeviceDefinition getDeviceByNetworkId(long networkId) {
        MidiDeviceDefinition cached = devicesPerNetworkId.get(networkId);
        if (cached != null && devices.get(cached.getDeviceName()) == cached) {
            return cached;
        }
        MidiDeviceDefinition device = devices.values()
                .stream()
                .filter(d -> d.matchNetworkId(networkId))
                .findFirst()
                .orElseThrow(() -> new MidiConfigError("Device with network id 0x%08X not found".formatted(networkId)));
        devicesPerNetworkId.put(networkId, device);
        return device;
    }

    private boolean checkDefinitionFilename(MidiDeviceDefinition midiDevice) {
        String deviceName = midiDevice.getDeviceName();
        String fileName = midiDevice.getDefinitionFile()
                .getName();
        // Windows file systems are case-insensitive and the library contains legacy names such as
        // Daw.yml for device "DAW" or CS2X-presets.yml for device "CS2x".
        if (!fileName.regionMatches(true, 0, deviceName, 0, deviceName.length())) {
            log.error("{} does not start with the name of the device {}", midiDevice.getDefinitionFile()
                    .getAbsolutePath(), deviceName);
            return false;
        }
        return true;
    }

    private Optional<MidiDeviceDefinition> sanityCheck(MidiDeviceDefinition midiDevice) {
        if (midiDevice.getPresetFormat() == null && !midiDevice.getDeviceName()
                .equals(SPECIAL_MIDI_DEVICE_DAW)) {
            log.error("{} is mandatory for device {}", MidiBankFormat.class.getSimpleName(), midiDevice.getDeviceName());
            return Optional.empty();
        }
        return Optional.of(midiDevice);
    }

    /**
     * Custom banks are subfolders of the mode folder
     */
    private void collectModeBanks(MidiDeviceDefinition device, Path modePath, MidiDeviceMode mode) {
        try (Stream<Path> bankPaths = Files.list(modePath)) { // List bank directories
            bankPaths
                    .filter(Files::isDirectory) // Only process directories (banks)
                    .forEach(bankPath -> {
                        String bankName = bankPath.getFileName()
                                .toString();
                        MidiDeviceBank bank = getOrCreateBank(device, mode, bankName);

                        // Now process .syx files within this bank
                        collectCustomBankPatches(device, bankPath, bank);
                    });
        } catch (IOException e) {
            log.warn("Unable to read mode folder: {}", modePath.toString(), e);
        }
    }

    private MidiDeviceBank getOrCreateBank(MidiDeviceDefinition device, MidiDeviceMode mode, String bankName) {
        MidiDeviceBank bank = mode.getBanks()
                .get(bankName);
        if (bank == null) {
            bank = new MidiDeviceBank();
            bank.setName(bankName);
            bank.setPresetFormat(device.getPresetFormat());
            mode.getBanks()
                    .put(bankName, bank);
        }
        return bank;
    }

    private MidiDeviceMode getOrCreateMode(MidiDeviceDefinition device, String modeName) {
        MidiDeviceMode mode = device.getDeviceModes()
                .get(modeName);
        if (mode == null) {
            mode = new MidiDeviceMode();
            mode.setName(modeName);
            device.getDeviceModes()
                    .put(modeName, mode);
        }
        return mode;
    }

    /**
     * The {@link MidiPresetCategory#UNKNOWN} category must always be defined. We add it if it is missing
     */
    private void addUnknownCategory(MidiDeviceMode mode) {
        if (mode.getCategories()
                .stream()
                .filter(c -> c.name()
                        .equals(MidiPresetCategory.UNKNOWN))
                .findFirst()
                .isEmpty()) {
            ArrayList<MidiPresetCategory> categories = new ArrayList<>(mode.getCategories());
            categories.add(new MidiPresetCategory(MidiPresetCategory.UNKNOWN, MidiPresetCategoryType.REGULAR, List.of()));
            mode.setCategories(categories);
        }
    }

    private void setMappersName(MidiDeviceDefinition midiDeviceDefinition) {
        midiDeviceDefinition.getMappers()
                .forEach((mapperName, midiResponseMapper) -> {
                    midiResponseMapper.setName(mapperName);
                    midiResponseMapper.setDevice(midiDeviceDefinition);
                    midiResponseMapper.getFields()
                            .forEach((fieldName, field) -> {
                                field.setName(fieldName);
                            });
                });
    }

    private void setModeAndBankNames(MidiDeviceDefinition midiDeviceDefinition) {
        Map<String, MidiDeviceMode> deviceModes = midiDeviceDefinition.getDeviceModes();
        deviceModes
                .forEach((modeName, mode) -> {
                    mode.setName(modeName);
                    // mode inherit from device categories unless they are defined
                    if (mode.getCategories() == null || mode.getCategories()
                            .isEmpty()) {
                        mode.setCategories(midiDeviceDefinition.getCategories());
                    }
                    addUnknownCategory(mode);
                    mode.getBanks()
                            .forEach((bankName, bank) -> {
                                bank.setName(bankName);
                                bank.setPresetFormat(midiDeviceDefinition.getPresetFormat());
                            });
                });
        deviceModes
                .values()
                .stream()
                .filter(m -> m.getSubBanks() != null)
                .forEach(mode -> {
                    var subBanks = mode.getSubBanks();
                    String subBankMode = subBanks.getFromMode();
                    if (deviceModes.containsKey(subBankMode)) {
                        subBanks.setMode(deviceModes
                                .get(subBankMode));
                    } else {
                        throw new MidiConfigError("Unknown mode '%s' in subBank of mode '%s'".formatted(subBankMode, mode.getName()));
                    }
                });
    }

    private String getDevicesNames() {

        return devices.isEmpty() ? "empty" : devices.keySet()
                .stream()
                .sorted()
                .collect(Collectors.joining(","));
    }

    /**
     * Merge the user settings with the initial ones
     *
     * @param org  original settings chipped with the tool
     * @param user custom settings defined by the end user
     * @return merged setting
     */
    private MidiDeviceDefinition mergeDevices(MidiDeviceDefinition org, MidiDeviceDefinition user) {
        // The device name and brand of a factory definition are immutable.
        if (user.getInputMidiDevice() != null) {
            org.setInputMidiDevice(user.getInputMidiDevice());
        }
        if (user.getOutputMidiDevice() != null) {
            org.setOutputMidiDevice(user.getOutputMidiDevice());
        }
        if (user.getInactivityTimeoutMs() != null) {
            org.setInactivityTimeoutMs(user.getInactivityTimeoutMs());
        }
        if (user.getOutputBandWidth() != null) {
            org.setOutputBandWidth(user.getOutputBandWidth());
        }
        if (user.getSysExPauseMs() != null) {
            org.setSysExPauseMs(user.getSysExPauseMs());
        }
        if (user.getDawMidiDevice() != null) {
            org.setDawMidiDevice(user.getDawMidiDevice());
        }
        if (user.getRemotePassword() != null) {
            org.setRemotePassword(user.getRemotePassword());
        }
        if (user.getWakeUpMidiInterface() != null) {
            org.setWakeUpMidiInterface(user.getWakeUpMidiInterface());
        }
        if (user.getFirewall()
                .isEnabled()) {
            org.setFirewall(MidiFirewall.merge(org.getFirewall(), user.getFirewall()));
        }
        mergeControllers(org, user);
        for (var mode : user.getDeviceModes()
                .values()) {
            if (!org.getDeviceModes()
                    .containsKey(mode.getName())) {
                org.getDeviceModes()
                        .put(mode.getName(), mode);
            } else {
                mergeMode(org.getDeviceModes()
                        .get(mode.getName()), mode);
            }
        }
        var notOverriddenMacros = org.getMacros()
                .stream()
                .filter(m -> user.getMacros()
                        .stream()
                        .filter(um -> um.name()
                                .equals(m.name()))
                        .findFirst()
                        .isEmpty());
        org.setMacros(Stream.concat(notOverriddenMacros, user.getMacros()
                        .stream())
                .toList());
        return org;
    }

    /**
     * Merge the user controllers over the factory ones, by {@link ControllerKey}. A user
     * controller with the same key as a factory controller overrides its name and range.
     */
    private void mergeControllers(MidiDeviceDefinition org, MidiDeviceDefinition user) {
        if (user.getControllers() == null || user.getControllers()
                .isEmpty()) {
            return;
        }
        Map<ControllerKey, MidiDeviceController> merged = new LinkedHashMap<>();
        if (org.getControllers() != null) {
            org.getControllers()
                    .forEach(controller -> merged.put(controller.getKey(), controller));
        }
        for (MidiDeviceController controller : user.getControllers()) {
            MidiDeviceController previous = merged.put(controller.getKey(), controller);
            if (previous != null) {
                log.info("Device '{}': user controller '{}' overrides '{}' ({})",
                        org.getDeviceName(), controller.getName(), previous.getName(), controller.getKey());
            }
        }
        org.setControllers(new ArrayList<>(merged.values()));
    }

    private void mergeMode(MidiDeviceMode org, MidiDeviceMode current) {
        for (var bank : current.getBanks()
                .values()) {
            if (!org.getBanks()
                    .containsKey(bank.getName())) {
                org.getBanks()
                        .put(bank.getName(), bank);
            } else {
                mergeBank(org.getBanks()
                        .get(bank.getName()), bank);
            }
        }
    }

    private void mergeBank(MidiDeviceBank org, MidiDeviceBank current) {
        for (var preset : current.getPresets()) {
            if (!org.getPresets()
                    .contains(preset)) {
                org.getPresets()
                        .add(preset);
            }
        }
    }

    private void checkLoaded() {
        if (!loaded) {
            throw new MidiConfigError("MidiDeviceLibrary not loaded");
        }
    }

    /**
     * Load the YAML file dedicated to a specific midi device in the library
     *
     * @param devices
     * @param midiDeviceFile Configuration file for the device (in YAML)
     * @return the definition including macros
     */
    private Optional<MidiDeviceDefinition> loadMidiDeviceDefinition(Map<String, MidiDeviceDefinition> devices, File midiDeviceFile) {
        log.debug("Load {}", midiDeviceFile.toString());
        try {
            SimpleModule module = new SimpleModule();
            module.addDeserializer(CommandMacro.class, new CommandMacroDeserializer(midiDeviceFile));
            module.addDeserializer(MidiPresetCategory.class, new MidiPresetCategoryDeserializer());
            module.addDeserializer(MidiDevicePreset.class, new MidiDevicePresetDeserializer(devices, midiDeviceFile));
            module.addDeserializer(MidiDeviceController.class, new MidiDeviceControllerDeserializer());
            module.addDeserializer(MidiPresetDomain.class, new MidiPresetDomainDeserializer(midiDeviceFile));
            module.addDeserializer(MidiFirewallRule.class, new MidiFirewallRuleDeserializer());
            module.addDeserializer(int.class, new IntegerDeserializer());

            var mapper = YAMLMapper.builder()
                    .addModule(module)
                    .disable(MapperFeature.INFER_CREATOR_FROM_CONSTRUCTOR_PROPERTIES)
                    .disable(MapperFeature.DETECT_PARAMETER_NAMES)
                    .build();
            MidiDeviceDefinition midiDeviceDefinition = mapper.readValue(midiDeviceFile, MidiDeviceDefinition.class);
            // cleanup: remove null elements
            midiDeviceDefinition.setMacros(Optional.ofNullable(midiDeviceDefinition.getMacros())
                    .map(macros -> macros
                            .stream()
                            .filter(Objects::nonNull)
                            .toList())
                    .orElse(List.of()));
            setMappersName(midiDeviceDefinition);
            setModeAndBankNames(midiDeviceDefinition);
            midiDeviceDefinition.setDefinitionFile(midiDeviceFile);
            setRemoteMidiPorts(midiDeviceDefinition);
            return Optional.of(midiDeviceDefinition);
        } catch (Exception e) {
            log.error("Unable to load {}", midiDeviceFile.toString(), e);
            return Optional.empty();
        }
    }

    /**
     * Complete remote midi ports with the name of the device.
     * <p>Only a genuine {@code host:port} remote endpoint (numeric port) is completed with the device name.
     * A hardware MIDI port name containing a colon (ex: {@code debug: port 1}) is left untouched.</p>
     */
    private void setRemoteMidiPorts(MidiDeviceDefinition midiDeviceDefinition) {
        String outputMidiDevice = midiDeviceDefinition.getOutputMidiDevice();
        if (outputMidiDevice != null && NetworkMidiOutPort.isRemoteHostPort(outputMidiDevice)) {
            outputMidiDevice = "%s:%s".formatted(outputMidiDevice, midiDeviceDefinition.getDeviceName());
            midiDeviceDefinition.setOutputMidiDevice(outputMidiDevice);
            midiDeviceDefinition.setInputMidiDevice(outputMidiDevice);
        }
    }

    /**
     * Bind the password of a remote device to its final network definition.
     * <p>Called after the user settings are merged, so the password travels with the definition
     * used by {@link NetworkMidiOutPort} when the session is opened.</p>
     */
    private void registerRemoteCredentials(MidiDeviceDefinition device) {
        String outputMidiDevice = device.getOutputMidiDevice();
        if (outputMidiDevice != null && NetworkMidiOutPort.isRemoteAddress(outputMidiDevice)) {
            NetworkClientCredentials.setPassword(outputMidiDevice, device.getRemotePassword());
        }
    }

    /**
     * Update the network credentials after a successful edition in the device ports dialog.
     * <p>The previous definition is forgotten so a removed or changed endpoint does not keep an
     * obsolete password in memory.</p>
     *
     * @param device             the updated definition
     * @param previousDefinition the remote definition used before the edition, can be null
     */
    public void applyRemoteAccess(MidiDeviceDefinition device, String previousDefinition) {
        if (previousDefinition != null && !previousDefinition.equals(device.getOutputMidiDevice())) {
            NetworkClientCredentials.setPassword(previousDefinition, null);
        }
        registerRemoteCredentials(device);
    }

    /**
     * Resolve all controllers macros
     */
    private void setControllerSysExTemplate() {
        for (MidiDeviceDefinition device : devices.values()) {
            device.getControllers()
                    .stream()
                    .filter(c -> c.getType() == ControllerValueType.SYSEX)
                    .forEach(c -> {
                        List<CommandCall> commandCalls = CommandCall.parse(device.getDefinitionFile(), device, c.getIdentity());
                        if (commandCalls.size() != 1) {
                            throw new IllegalArgumentException("Expected 1 CommandCall, got " + commandCalls.size());
                        }
                        List<MidiRequest> expandedTexts = midiDeviceRequester.expand(device, device.getDefinitionFile(), null, c.getIdentity());
                        if (expandedTexts.isEmpty()) {
                            throw new IllegalArgumentException("Expected at least 1 MidiRequest expanding controller " + c.getIdentity());
                        }
                        c.setSysExTemplates(expandedTexts.stream()
                                .map(SysExTemplate::of)
                                .toList());
                    });
        }
    }
}
