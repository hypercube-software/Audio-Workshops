package com.hypercube.mpm.app;

import tools.jackson.databind.MapperFeature;
import tools.jackson.databind.SerializationFeature;
import tools.jackson.databind.module.SimpleModule;
import tools.jackson.dataformat.yaml.YAMLMapper;
import com.hypercube.mpm.config.MpmFolders;
import com.hypercube.mpm.javafx.error.ApplicationError;
import com.hypercube.mpm.javafx.widgets.dialog.generic.GenericDialogController;
import com.hypercube.mpm.model.DeviceState;
import com.hypercube.mpm.model.MainModel;
import com.hypercube.mpm.model.Patch;
import com.hypercube.workshop.midiworkshop.api.MidiPortsManager;
import com.hypercube.workshop.midiworkshop.api.errors.MidiError;
import com.hypercube.workshop.midiworkshop.api.presets.MidiPresetCategory;
import com.hypercube.workshop.midiworkshop.api.presets.MidiPresetConsumer;
import com.hypercube.workshop.midiworkshop.api.presets.crawler.CrawlingDomain;
import com.hypercube.workshop.midiworkshop.api.presets.crawler.MidiPresetCrawler;
import com.hypercube.workshop.midiworkshop.api.sysex.library.MidiDeviceLibrary;
import com.hypercube.workshop.midiworkshop.api.sysex.library.device.MidiDeviceBank;
import com.hypercube.workshop.midiworkshop.api.sysex.library.device.MidiDeviceDefinition;
import com.hypercube.workshop.midiworkshop.api.sysex.library.device.MidiDeviceMode;
import com.hypercube.workshop.midiworkshop.api.sysex.library.device.MidiDevicePreset;
import com.hypercube.workshop.midiworkshop.api.sysex.library.importer.PatchImporter;
import com.hypercube.workshop.midiworkshop.api.sysex.library.io.MidiDeviceRequester;
import com.hypercube.workshop.midiworkshop.api.sysex.library.io.response.MidiRequestResponse;
import com.hypercube.workshop.midiworkshop.api.sysex.library.io.response.SysExUpdateListener;
import com.hypercube.workshop.midiworkshop.api.sysex.macro.CommandCall;
import com.hypercube.workshop.midiworkshop.api.sysex.yaml.mixin.MidiDeviceBankMixin;
import com.hypercube.workshop.midiworkshop.api.sysex.yaml.mixin.MidiDeviceDefinitionMixin;
import com.hypercube.workshop.midiworkshop.api.sysex.yaml.mixin.MidiDeviceModeMixin;
import com.hypercube.workshop.midiworkshop.api.sysex.yaml.serializer.MidiDevicePresetSerializer;
import com.hypercube.workshop.midiworkshop.api.thread.CancelNotifier;
import javafx.scene.Scene;
import javafx.stage.FileChooser;
import javafx.stage.Window;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.sound.midi.InvalidMidiDataException;
import javax.sound.midi.MidiEvent;
import javax.sound.midi.SysexMessage;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.PrintWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * This class is used to talk to the hardware device
 * <ul>
 *     <li>Collects presets names</li>
 *     <li>Query the device with SysEx and get the response</li>
 *     <li>Send SysEx files to the device</li>
 *     <li>Save the current preset to disk</li>
 * </ul>
 */
@Service
@Slf4j
@RequiredArgsConstructor
public class DeviceToolBox {
    private final MidiDeviceLibrary midiDeviceLibrary;
    private final MidiPortsManager midiPortsManager;
    private final DeviceStateManager deviceStateManager;
    private final PatchesManager patchesManager;
    private final MidiPresetCrawler midiPresetCrawler;
    private final MidiDeviceRequester midiDeviceRequester;
    private final PatchImporter patchImporter;
    private File initialDirectory;

    private static File getBankFolder(String deviceMode, String bankName, MidiDeviceDefinition midiDeviceDefinition) {
        String fullPath = "%s/%s/%s/%s".formatted(
                midiDeviceDefinition.getDefinitionFile()
                        .getParentFile()
                        .getAbsolutePath(),
                midiDeviceDefinition.getDeviceName(),
                deviceMode,
                bankName);
        return new File(fullPath);
    }

    public static void deleteBankFolder(File bankFolder) {
        if (bankFolder.exists()) {
            try (Stream<Path> walk = Files.walk(bankFolder.toPath())) {
                walk.sorted(Comparator.reverseOrder())
                        .forEach(p -> {
                            try {
                                Files.delete(p);
                            } catch (IOException e) {
                                log.error("Unable to delete {}", p.getFileName());
                            }
                        });
            } catch (IOException e) {
                log.error("Unable to inspect folder {}", bankFolder);
            }
        }
    }

    public void deleteCustomPatch(Patch patch) {
        if (patch.getFilename() != null) {
            midiDeviceLibrary.getDevice(patch.getDevice())
                    .ifPresent(device -> {
                        File patchFile = new File(getBankFolder(patch.getMode(), patch.getBank(), device), patch.getFilename());
                        if (GenericDialogController.ask("Delete patch '" + patch.getFilename() + "'", "Are you sure you want to delete this patch ?")) {
                            log.info("Delete files {}", patchFile);
                            if (patchFile.delete()) {
                                patchesManager.setCurrentPatch(null);
                                midiDeviceLibrary.collectCustomBanksAndPatches(device);
                                patchesManager.refreshPatches();
                            } else {
                                GenericDialogController.error("Error", "Unable to delete patch '" + patch.getFilename() + "'");
                            }
                        }
                    });
        }
    }

    public void dumpPresets(CrawlingDomain crawlingDomain, MidiPresetConsumer guiMidiPresetConsumer, CancelNotifier cancelNotifier) {
        SimpleModule module = new SimpleModule();
        module.addSerializer(MidiDevicePreset.class, new MidiDevicePresetSerializer());
        var mapper = YAMLMapper.builder()
                .enable(SerializationFeature.ORDER_MAP_ENTRIES_BY_KEYS)
                .addMixIn(MidiDeviceBank.class, MidiDeviceBankMixin.class)
                .addMixIn(MidiDeviceDefinition.class, MidiDeviceDefinitionMixin.class)
                .addMixIn(MidiDeviceMode.class, MidiDeviceModeMixin.class)
                .addModule(module)
                .disable(MapperFeature.DETECT_PARAMETER_NAMES)
                .build();
        try (PrintWriter out = new PrintWriter(new FileOutputStream("%s-presets.yml".formatted(crawlingDomain.device())))) {
            MidiDeviceDefinition midiDeviceDefinitionWithPresets = new MidiDeviceDefinition();
            MidiPresetConsumer midiPresetConsumer = forgeMidiPresetConsumer(guiMidiPresetConsumer, midiDeviceDefinitionWithPresets);
            midiPresetCrawler.crawlAllPatches(crawlingDomain, midiPresetConsumer, cancelNotifier);
            mapper.writeValue(out, midiDeviceDefinitionWithPresets);
        } catch (IOException e) {
            throw new ApplicationError("Unexpected error dumping presets from device '%s'".formatted(crawlingDomain.device()), e);
        }
    }

    /**
     * Request a command to a device and return the response
     * <ul>
     *     <li>{@code command} can be a macro call like A(p1,p2)</li>
     *     <li>{@code command} can be a raw SysEx like F0 20 32 44 F7</li>
     * </ul>
     */
    public Optional<byte[]> request(MidiDeviceDefinition device, CommandCall commandCall, Consumer<MidiRequestResponse> requestLogger, SysExUpdateListener sysExUpdateListener) {
        try {
            try (var output = midiPortsManager.getOutput(device.getOutputMidiDevice())
                    .orElse(null)) {
                if (output == null) {
                    String msg = "Output MIDI Device not found: %s".formatted(device.getOutputMidiDevice());
                    log.warn(msg);
                    requestLogger.accept(MidiRequestResponse.of(msg));
                    return Optional.empty();
                }
                try (var input = midiPortsManager.getInput(device.getInputMidiDevice())
                        .orElse(null)) {
                    if (input == null) {
                        String msg = "Input MIDI Device not found: %s".formatted(device.getInputMidiDevice());
                        log.warn(msg);
                        requestLogger.accept(MidiRequestResponse.of(msg));
                        return Optional.empty();
                    }
                    output.open();
                    input.open();
                    // execute the request
                    var midiRequestResponse = midiDeviceRequester.queryAndAggregate(device, input, output, commandCall, sysExUpdateListener);
                    // display the response
                    Optional.ofNullable(requestLogger)
                            .ifPresent(rl -> rl.accept(midiRequestResponse));
                    // return the response payload
                    byte[] response = midiRequestResponse.response();
                    return response == null || response.length == 0 ? Optional.empty() : Optional.of(response);
                }
            }
        } catch (Exception e) {
            Optional.ofNullable(requestLogger)
                    .ifPresent(r -> r.accept(MidiRequestResponse.of(e.getMessage())));
        }
        return Optional.empty();
    }

    public void restoreSysEx(Scene scene) {
        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Restore SysEx");
        if (initialDirectory == null) {
            initialDirectory = MpmFolders.getDataFolder();
        }
        fileChooser.setInitialDirectory(initialDirectory);
        fileChooser.getExtensionFilters()
                .addAll(
                        new FileChooser.ExtensionFilter("System Exclusive", "*.syx"),
                        new FileChooser.ExtensionFilter("All", "*.*")
                );

        Window stage = scene.getWindow();

        File file = fileChooser.showOpenDialog(stage);
        if (file != null) {
            try {
                initialDirectory = file.getParentFile();
                restoreSysEx(file);
                GenericDialogController.info("SysEx restored", """
                        The device have successfully received the SysEx file.
                        """);
            } catch (Exception e) {
                GenericDialogController.error("SysEx not restored", e.getMessage());
            }
        }
    }

    /**
     * Request a device to dump the current preset in a SysEx file. Existing file is overridden
     *
     * @param currentPatch used to forge teh patch file
     */
    public void updateOrCreatePatch(Patch currentPatch) {
        final String selectedBank;
        final String selectedMode;
        final String patchName;
        final String patchFilename;
        final int categoryCode;
        final DeviceState state = MainModel.getObservableInstance()
                .getCurrentDeviceState();
        if (state == null) {
            return;
        }
        final String deviceName = state
                .getId()
                .getName();
        final MidiDeviceDefinition device = midiDeviceLibrary.getDevice(deviceName)
                .orElse(null);
        if (device == null) {
            return;
        }
        final List<String> selectedBanks = state.getSelectedBankNames();
        final List<MidiPresetCategory> selectedCategories = state.getCurrentSelectedCategories();

        if (currentPatch != null) {
            if (currentPatch.getFilename() == null) {
                GenericDialogController.error("Patch selection error", "You can't update a factory preset");
                return;
            } else if (!GenericDialogController.ask("Patch update confirmation", "You are about to override patch '%s'".formatted(currentPatch.getFilename()))) {
                return;
            }
            selectedMode = currentPatch.getMode();
            selectedBank = currentPatch.getBank();
            patchFilename = currentPatch.getFilename();
            patchName = currentPatch.getName();
            categoryCode = device.getCategoryCode(device.getMode(selectedMode)
                    .orElseThrow(), currentPatch.getCategory());
        } else {
            selectedMode = state.getId()
                    .getMode();
            selectedBank = selectedBanks.size() == 1 ? selectedBanks.getFirst() : null;
            if (selectedBank == null) {
                GenericDialogController.error("Bank Not Selected", "Select a single bank first before saving patch");
                return;
            }
            if (selectedCategories.size() != 1) {
                GenericDialogController.error("Categories Not Selected", "Select exactly one categoryCode before saving patch");
                return;
            }
            patchName = GenericDialogController.input("Enter a new patch name", "Patch name:")
                    .orElse(null);
            if (patchName == null) {
                return;
            }
            patchFilename = "[%s] %s.syx".formatted(
                    selectedCategories.stream()
                            .map(MidiPresetCategory::name)
                            .collect(Collectors.joining(",")), patchName);
            categoryCode = device.getCategoryCode(device.getMode(selectedMode)
                    .orElseThrow(), selectedCategories.getFirst()
                    .name());
        }
        final String backupCommand = device.getMode(selectedMode)
                .map(MidiDeviceMode::getBackupCommand)
                .orElse(null);
        if (backupCommand == null) {
            GenericDialogController.error("Unable to query device '%s'".formatted(deviceName), "This device has no 'backupCommand' defined for mode '%s'".formatted(selectedMode));
            return;
        }
        var parsedCommand = CommandCall.parse(device, backupCommand);
        if (parsedCommand.size() != 1) {
            GenericDialogController.error("Unable to query device '%s'".formatted(deviceName), "This device has an invalid 'backupCommand' defined for mode '%s', it does not contains exactly 1 macro".formatted(selectedMode));
            return;
        }
        CommandCall commandCall = parsedCommand.getFirst();
        File patchFile = new File(getBankFolder(selectedMode, selectedBank, device), patchFilename);
        log.info("Save current preset to {}", patchFile);
        Consumer<MidiRequestResponse> requestLogger = requestResponse -> {
            if (requestResponse.hasError()) {
                log.error(requestResponse.errorMessage());
                GenericDialogController.error("SysEx not saved", requestResponse.errorMessage());
            }
        };
        request(device, commandCall, requestLogger, null).ifPresentOrElse(response ->
                        createCustomPatch(device, selectedMode, categoryCode, patchName, patchFile, response),
                () -> log.error("Received nothing from device '{}'!", device.getDeviceName()));
    }

    public void createBank(String deviceName, String deviceMode, String bankName) {
        midiDeviceLibrary.getDevice(deviceName)
                .ifPresent(device -> {
                    File bankFolder = getBankFolder(deviceMode, bankName, device);
                    log.info("Create bank folder {}", bankFolder);
                    bankFolder.mkdirs();
                    midiDeviceLibrary.collectCustomBanksAndPatches(device);
                    device.getMode(deviceMode)
                            .ifPresent(MidiDeviceMode::refreshBanksMap);
                    refreshUI(device);
                });
    }

    public void deleteBank(String deviceName, String deviceMode, String bankName) {
        midiDeviceLibrary.getDevice(deviceName)
                .ifPresent(device -> {
                    File bankFolder = getBankFolder(deviceMode, bankName, device);
                    log.info("Delete bank folder {}", bankFolder);
                    deleteBankFolder(bankFolder);
                    device.getMode(deviceMode)
                            .ifPresent(m -> {
                                m.getBanks()
                                        .remove(bankName);
                                m.refreshBanksMap();
                            });
                    refreshUI(device);
                });
    }

    private void restoreSysEx(File file) {
        try {
            byte[] data = Files.readAllBytes(file.toPath());
            MidiEvent msg = new MidiEvent(new SysexMessage(data, data.length), 0);
            Optional.ofNullable(MainModel.getObservableInstance()
                            .getCurrentDeviceState())
                    .ifPresent(state -> state.getMidiOutPort()
                            .send(msg));
        } catch (IOException | InvalidMidiDataException e) {
            throw new MidiError(e);
        }

    }

    /**
     * This method return a method updating the output device
     *
     * @param guiMidiPresetConsumer this consumer will be also called to update the UI
     * @param output                device to be updated before being saved to disk
     * @return the midi consumer
     */
    private MidiPresetConsumer forgeMidiPresetConsumer(MidiPresetConsumer guiMidiPresetConsumer, MidiDeviceDefinition output) {
        return (device, midiPreset, currentCount, totalCount) -> {
            output.setDeviceName(device.getDeviceName());
            output.setBrand(device.getBrand());
            String modeName = midiPreset.getId()
                    .deviceMode();
            String bankName = midiPreset.getId()
                    .bankName();
            MidiDeviceMode mode = output.getDeviceModes()
                    .get(modeName);
            if (mode == null) {
                mode = new MidiDeviceMode();
                mode.setName(modeName);
                output.getDeviceModes()
                        .put(modeName, mode);
            }
            MidiDeviceBank bank = mode.getBank(bankName)
                    .orElse(null);
            if (bank == null) {
                bank = new MidiDeviceBank();
                bank.setName(bankName);
                bank.setPresetFormat(device.getPresetFormat());
                mode.getBanks()
                        .put(bankName, bank);
            }
            String command = midiPreset.getCommand();
            List<String> drumMap = midiPreset.getDrumKitNotes()
                    .stream()
                    .map(drumKitNote -> "%02X | %s".formatted(drumKitNote.note(), drumKitNote.title()))
                    .toList();
            MidiDevicePreset midiDevicePreset = new MidiDevicePreset(null, midiPreset.getId()
                    .name(), command, midiPreset.getId()
                    .category(), "", drumMap);
            bank.getPresets()
                    .add(midiDevicePreset);
            guiMidiPresetConsumer.onNewMidiPreset(device, midiPreset, currentCount, totalCount);
        };
    }

    private void createCustomPatch(MidiDeviceDefinition device, String selectedMode, int categoryCode, String patchName, File patchFile, byte[] response) {
        log.info("Received {} bytes", response.length);
        try {
            patchImporter.importSysExPayload(device, selectedMode, patchName, categoryCode, response, patchFile);
            GenericDialogController.info("SysEx saved", patchFile.getAbsolutePath());
        } catch (Exception e) {
            log.error("Unable to save {}: {}", patchFile, e.getMessage());
            GenericDialogController.error("SysEx not saved", e.getMessage());
        }
        midiDeviceLibrary.collectCustomBanksAndPatches(device);
        patchesManager.refreshPatches();
    }

    private void refreshUI(MidiDeviceDefinition device) {
        deviceStateManager.refreshModeProperties(device, MainModel.getObservableInstance()
                .getCurrentDeviceState());
    }
}
