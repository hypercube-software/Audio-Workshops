package com.hypercube.mpm.app;

import com.hypercube.mpm.config.ConfigurationService;
import com.hypercube.mpm.config.MpmSettingsService;
import com.hypercube.mpm.config.ProjectConfiguration;
import com.hypercube.mpm.midi.MidiInputs;
import com.hypercube.mpm.javafx.bootstrap.JavaFXApplication;
import com.hypercube.mpm.javafx.widgets.dialog.generic.GenericDialogController;
import com.hypercube.mpm.javafx.widgets.dialog.progress.ProgressDialog;
import com.hypercube.mpm.javafx.widgets.dialog.progress.ProgressDialogController;
import com.hypercube.mpm.model.DeviceState;
import com.hypercube.mpm.model.DeviceStateId;
import com.hypercube.mpm.model.MainModel;
import com.hypercube.mpm.model.Patch;
import com.hypercube.util.javafx.controller.DialogController;
import com.hypercube.util.javafx.controller.DialogIcon;
import com.hypercube.util.javafx.model.ModelHelper;
import com.hypercube.util.javafx.worker.LongWork;
import com.hypercube.workshop.midiworkshop.api.errors.MidiConfigError;
import com.hypercube.workshop.midiworkshop.api.errors.MidiError;
import com.hypercube.workshop.midiworkshop.api.ports.local.out.MidiOutPort;
import com.hypercube.workshop.midiworkshop.api.presets.MidiPresetCategory;
import com.hypercube.workshop.midiworkshop.api.sysex.library.device.MidiDeviceBank;
import com.hypercube.workshop.midiworkshop.api.sysex.library.device.MidiDeviceDefinition;
import com.hypercube.workshop.midiworkshop.api.sysex.library.device.MidiDeviceMode;
import com.hypercube.workshop.midiworkshop.api.thread.CancelNotifier;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CancellationException;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;
import java.util.stream.Collectors;

/**
 * This class takes care of the device states displayed in the GUI
 * <ul>
 *     <li>When the user select another device, the "gui state" of the current one need to be saved</li>
 *     <li>When the user select the previous one, the "gui state" is restored</li>
 *     <li>The class {@link DeviceStateId} take a central role in this process</li>
 *     <ul>
 *         <li>it depicts what the user has selected: a device, a mode and a channel</li>
 *         <li>Multichannel devices will have 16 {@link DeviceState} in memory if the user select all of them</li>
 *         <li>When the user select for the very fist time a {@link DeviceStateId} we create it</li>
 *     </ul>
 * </ul>
 * <p>Under the hood all states are saved in the map {@link MainModel#getDeviceStates()} which is not observable</p>
 * <p>The key for this map is obviously a {@link DeviceStateId}</p>
 */
@Service
@Slf4j
public class DeviceStateManager {
    private static final long WAKE_UP_DURATION_MS = 4000;

    private final MainModel model;
    private final ConfigurationService configurationService;
    private final PatchesManager patchesManager;
    private final MidiDeviceSyncService midiDeviceSyncService;
    private final MpmSettingsService mpmSettingsService;

    public DeviceStateManager(ConfigurationService configurationService, PatchesManager patchesManager,
                              MidiDeviceSyncService midiDeviceSyncService, MpmSettingsService mpmSettingsService) {
        this.configurationService = configurationService;
        this.patchesManager = patchesManager;
        this.midiDeviceSyncService = midiDeviceSyncService;
        this.mpmSettingsService = mpmSettingsService;
        this.model = MainModel.getObservableInstance();
    }

    public void onModeChanged(String selectedMode) {
        if (model.getCurrentDeviceState() == null || selectedMode == null || selectedMode.isEmpty()) {
            return;
        }
        var device = getSelectedDevice();
        var currentState = model.getCurrentDeviceState();
        log.info("Switch from mode '{}' to mode '{}'", currentState.getId()
                .getMode(), selectedMode);
        var stateId = getOrCreateDeviceStateId(device, selectedMode);
        currentState = model.getDeviceStates()
                .get(stateId);
        updateLastUsed(model, currentState);
        model.setCurrentDeviceState(currentState);
        refreshModeProperties(device, currentState);
        currentState.setCurrentSelectedCategories(new ArrayList<>());
        currentState.setSelectedBankNames(new ArrayList<>());
        currentState.setCurrentSearchOutput(null);
    }

    /**
     * Create a device state in the map {@link MainModel#getDeviceStates()} if needed
     * <p>This does NOT update the UI</p>
     *
     * @param id            state key used to store it in the map
     * @param selectedPatch optional, can be null
     */
    public void initDeviceStateFromConfig(DeviceStateId id, Patch selectedPatch) {
        var device = getMidiDeviceDefinition(id);
        DeviceStateId stateId = new DeviceStateId(id.getName(), id.getMode(), selectedPatch == null ? id.getChannel() : selectedPatch.getChannel());
        DeviceState deviceState = model.getDeviceStates()
                .get(stateId);
        if (deviceState == null) {
            // Keep the same observable instance in the map and in currentDeviceState
            deviceState = ModelHelper.forgeMMVM(new DeviceState());
            deviceState.setId(stateId);
            model.getDeviceStates()
                    .put(deviceState.getId(), deviceState);
        } else if (selectedPatch != null) {
            deviceState.setCurrentSelectedCategories(new ArrayList<>());
            deviceState.setSelectedBankNames(new ArrayList<>());
            deviceState.setCurrentSearchOutput(new ArrayList<>());
        }
        if (deviceState.getMidiOutPort() == null) {
            updateDeviceStateOutputMidiPort(device, deviceState);
        }
        if (selectedPatch != null) {
            clearOtherModePatches(selectedPatch);
            deviceState.setCurrentPatch(selectedPatch);
        }
    }

    /**
     * Only one patch can be active per device at a time: restoring a patch in a mode removes the
     * patches previously restored for the other modes of the same device.
     */
    private void clearOtherModePatches(Patch selectedPatch) {
        model.getDeviceStates()
                .values()
                .forEach(state -> {
                    if (state.getId()
                            .getName()
                            .equals(selectedPatch.getDevice())
                            && !java.util.Objects.equals(state.getId()
                            .getMode(), selectedPatch.getMode())
                            && state.getCurrentPatch() != null) {
                        log.info("Clear patch '{}' from mode '{}' on device '{}' (restoring mode '{}')",
                                state.getCurrentPatch()
                                        .getName(), state.getId()
                                        .getMode(), selectedPatch.getDevice(), selectedPatch.getMode());
                        state.setCurrentPatch(null);
                    }
                });
    }

    public void onChannelChanged(MainModel model, Integer channel) {
        var state = model.getCurrentDeviceState();
        if (state != null) {
            var id = new DeviceStateId(state.getId()
                    .getName(), state.getId()
                    .getMode(), channel);
            if (!model.getDeviceStates()
                    .containsKey(id)) {
                initDeviceStateFromConfig(id, null);
            }
            refreshCurrentDeviceState(id);
            saveDeviceState();
        }
    }

    /**
     * put back the current state to the map {@link MainModel#getDeviceStates()}
     * <p>Note that the state can be an observable one now</p>
     */
    public void saveDeviceState() {
        var current = model.getCurrentDeviceState();
        if (current == null) {
            return;
        }
        if (current.getId()
                .getName() != null) {
            log.info("##############################################");
            log.info("Save {} state: lastUsed: '{}' mode '{}' channel: '{}' selected bank '{}' selected categories '{}' selected patch '{}'",
                    current.getId()
                            .getName(),
                    current.isLastUsed(),
                    current.getId()
                            .getMode(),
                    current.getId()
                            .getChannel(),
                    current.getSelectedBankNames(),
                    current.getCurrentSelectedCategories(),
                    current.getCurrentPatch()
            );
            var target = model.getDeviceStates()
                    .get(current.getId());
            if (!target.getId()
                    .getName()
                    .equals(current.getId()
                            .getName())) {
                throw new IllegalStateException();
            }
            model.getDeviceStates()
                    .put(current.getId(), current);
        } else {
            log.info("Nothing to save, no device selected");
        }
        dumpStates();
    }

    /**
     * Update the view given a selected device
     */
    public void onDeviceChanged(MidiDeviceDefinition device) {
        if (device == null) {
            model.setCurrentDeviceState(null);
            model.setModeBanks(List.of());
            model.setModeCategories(List.of());
            model.setDeviceModes(List.of());
            model.setModeChannels(List.of());
        } else {
            final DeviceStateId id = getLastUsedDeviceStateId(device);
            refreshDeviceModes(device);
            refreshCurrentDeviceState(id);
        }
    }

    /**
     * Update the view regarding various lists of items related to the selected device mode
     * <ul>
     *     <li>Mode banks</li>
     *     <li>Mode categories</li>
     *     <li>Mode channels</li>
     * </ul>
     */
    public void refreshModeProperties(MidiDeviceDefinition device, DeviceState state) {
        log.info("---------------------------------------------------------------------------------");
        if (!state.getId()
                .getName()
                .equals(device.getDeviceName())) {
            log.error("Illegal State device ! It is %s instead of %s".formatted(state.getId()
                    .getName(), device.getDeviceName()));
            return;
        }
        log.info("Update mode properties: {}", state.getId()
                .getMode());
        MidiDeviceMode mode = device.getDeviceModes()
                .get(state.getId()
                        .getMode());
        if (mode != null) {
            Integer channel = state.getId()
                    .getChannel();
            List<MidiPresetCategory> categories = getModeCategories(mode, channel);
            log.info("Set {} categories from mode {}", categories.size(), mode.getName());
            model.setModeCategories(categories);
            List<Integer> modeChannels = mode.getAllChannels();
            log.info("Set {} channels from mode {}", modeChannels.size(), mode.getName());
            model.setModeChannels(modeChannels);
            List<String> banks = mode.getBanksForChannel(channel)
                    .stream()
                    .sorted((b1, b2) -> {
                        if (b1.getCommand() == null && b2.getCommand() != null) {
                            return 1;
                        } else if (b2.getCommand() == null && b1.getCommand() != null) {
                            return -1;
                        } else {
                            return b1.getName()
                                    .compareTo(b2.getName());
                        }
                    })
                    .map(MidiDeviceBank::getName)
                    .toList();
            log.info("Set {} banks from mode {} on channel {}", banks.size(), mode.getName(), channel);
            model.setModeBanks(banks);
        } else {
            log.warn("No mode selected, emptying everything...");
            model.setModeCategories(List.of());
            model.setModeBanks(List.of());
            model.setModeChannels(List.of());
        }
    }

    public void reloadMidiDeviceLibrary() {
        configurationService.forceLoadMidiDeviceLibrary();
        initModel();
        refreshDeviceStateOutputMidiPorts();
    }

    /**
     * Refresh the port-dependent state after a MIDI port scan or a device library edit, without
     * reloading the device library.
     *
     * @return true when the currently selected device disappeared and the selection was cleared
     */
    public boolean refreshAfterPortsScan() {
        initModel();
        refreshDeviceStateOutputMidiPorts();
        return clearSelectionIfCurrentDeviceUnavailable();
    }

    private boolean clearSelectionIfCurrentDeviceUnavailable() {
        String currentDeviceName = Optional.ofNullable(model.getCurrentDeviceState())
                .map(state -> state.getId()
                        .getName())
                .orElseGet(model::getSelectedDevice);
        if (currentDeviceName == null || currentDeviceName.isBlank()
                || buildDeviceList().contains(currentDeviceName)) {
            return false;
        }
        log.info("Selected device '{}' is no longer available, clearing selection", currentDeviceName);
        DeviceState currentState = model.getCurrentDeviceState();
        if (currentState != null) {
            currentState.setCurrentSearchOutput(List.of());
        }
        model.setSelectedDevice(null);
        model.setCurrentDeviceState(null);
        model.setDeviceModes(List.of());
        model.setModeBanks(List.of());
        model.setModeCategories(List.of());
        model.setModeChannels(List.of());
        return true;
    }

    @PostConstruct
    public void initModel() {
        model.setDevices(buildDeviceList());
        model.setMidiInPorts(buildMidiInPortsList());
        model.setMidiThruPorts(buildMidiThruPortsList());
    }

    public int getCurrentOutputChannel() {
        return model.getCurrentDeviceState()
                .getId()
                .getChannel();
    }

    /**
     * Restore the UI state of all devices when the application starts. The device states are
     * always restored from the project configuration; "Total recall on Start" only controls
     * whether the configured patches are also sent to the hardware.
     *
     * @return true when the configured patches must be recalled on the hardware
     */
    public boolean initDevicesOnStartup() {
        List<String> devices = model.getDevices();
        log.info("Midi Device Library active: {}", devices.size());
        if (devices.isEmpty()) {
            showFirstLaunchMessage();
            return false;
        }
        restoreDeviceStatesFromConfig();
        return mpmSettingsService.isTotalRecallOnStart();
    }

    /**
     * Reload the UI state from the project configuration after another project has been loaded.
     * Old states and their MIDI ports are discarded before restoring the configured patches.
     */
    public void restoreProjectFromConfig() {
        model.getDeviceStates()
                .values()
                .forEach(state -> {
                    MidiOutPort port = state.getMidiOutPort();
                    if (port != null) {
                        try {
                            port.close();
                        } catch (RuntimeException e) {
                            log.warn("Unable to close MIDI port '{}'", port.getName(), e);
                        }
                        state.setMidiOutPort(null);
                    }
                });
        model.getDeviceStates()
                .clear();
        model.setCurrentDeviceState(null);
        model.setModeCategories(List.of());
        model.setModeBanks(List.of());
        model.setModeChannels(List.of());
        restoreDeviceStatesFromConfig();
        refreshViewAfterRestore(configurationService.getProjectConfiguration());
    }

    /**
     * Restore the device states from the project configuration without sending any MIDI.
     * Must be called on the JavaFX thread for an immediate UI update.
     */
    public void restoreDeviceStatesFromConfig() {
        var sp = configurationService.getProjectConfiguration()
                .getSelectedPatches();
        for (Patch patch : sp) {
            initDeviceStateFromConfig(patch.getDeviceStateId(), patch);
            DeviceState state = model.getDeviceStates()
                    .get(patch.getDeviceStateId());
            if (state != null) {
                updateLastUsed(model, state);
            }
        }
    }

    /**
     * Restore the state of all devices selected in the project: UI first, then hardware.
     */
    public void initDevices() {
        var cfg = configurationService.getProjectConfiguration();
        List<String> devices = model.getDevices();
        log.info("Midi Device Library active: {}", devices.size());
        if (devices
                .isEmpty()) {
            showFirstLaunchMessage();
            return;
        }
        var sp = cfg.getSelectedPatches();
        if (sp.isEmpty()) {
            return;
        }
        restoreDeviceStatesFromConfig();
        refreshViewAfterRestore(cfg);
        recallConfiguredPatches();
    }

    /**
     * Send the configured patches to the hardware devices through the shared patch application
     * path: mode change only when needed, then the patch. The progress dialog is modal.
     */
    public void recallConfiguredPatches() {
        var sp = configurationService.getProjectConfiguration()
                .getSelectedPatches();
        if (sp.isEmpty()) {
            return;
        }
        runRecall("Restore %d device states...", "initDevices", forgeTargetsFromPatches(sp));
    }

    /**
     * Recall the selected device states: apply their current patch on the hardware.
     */
    public void recallDeviceStates(List<DeviceState> states) {
        List<MidiDeviceSyncService.PatchTarget> targets = new ArrayList<>();
        for (DeviceState state : states) {
            Patch patch = state.getCurrentPatch();
            if (patch == null) {
                continue;
            }
            MidiDeviceDefinition device = getMidiDeviceDefinition(state.getId());
            if (state.getMidiOutPort() == null) {
                updateDeviceStateOutputMidiPort(device, state);
            }
            targets.add(new MidiDeviceSyncService.PatchTarget(device, patch, state.getMidiOutPort()));
        }
        runRecall("Recall %d device states...", "recallDeviceStates", targets);
    }

    private void refreshViewAfterRestore(ProjectConfiguration cfg) {
        String deviceName = Optional.ofNullable(model.getCurrentDeviceState())
                .map(state -> state.getId()
                        .getName())
                .orElseGet(() -> Optional.ofNullable(cfg.getSelectedOutput())
                        .orElse(model.getSelectedDevice()));
        if (deviceName == null) {
            return;
        }
        cfg.getMidiDeviceLibrary()
                .getDevice(deviceName)
                .ifPresent(device -> {
                    onDeviceChanged(device);
                    patchesManager.refreshPatches();
                    saveDeviceState();
                });
    }

    private List<MidiDeviceSyncService.PatchTarget> forgeTargetsFromPatches(List<Patch> patches) {
        List<MidiDeviceSyncService.PatchTarget> targets = new ArrayList<>();
        for (Patch patch : patches) {
            DeviceState state = model.getDeviceStates()
                    .get(patch.getDeviceStateId());
            if (state == null) {
                initDeviceStateFromConfig(patch.getDeviceStateId(), patch);
                state = model.getDeviceStates()
                        .get(patch.getDeviceStateId());
            }
            MidiDeviceDefinition device = getMidiDeviceDefinition(patch.getDeviceStateId());
            if (state != null && state.getMidiOutPort() == null) {
                updateDeviceStateOutputMidiPort(device, state);
            }
            MidiOutPort port = state == null ? null : state.getMidiOutPort();
            targets.add(new MidiDeviceSyncService.PatchTarget(device, patch, port));
        }
        return targets;
    }

    private void runRecall(String headerFormat, String threadName, List<MidiDeviceSyncService.PatchTarget> targets) {
        if (targets.isEmpty()) {
            return;
        }
        var cfg = configurationService.getProjectConfiguration();
        CancelNotifier cancelNotifier = new CancelNotifier();
        ProgressDialogController dlg = DialogController.buildDialog(ProgressDialog.class, JavaFXApplication.getMainStage(), DialogIcon.NONE, true);
        dlg.updateTextHeader(headerFormat.formatted(targets.size()));
        dlg.setCancelNotifier(cancelNotifier);
        LongWork<Void> longWork = new LongWork<>(threadName, () -> {
            try {
                List<String> deviceNames = targets.stream()
                        .map(target -> target.device()
                                .getDeviceName())
                        .distinct()
                        .toList();
                List<String> wakeDevices = findDevicesToWake(cfg, deviceNames);
                int totalSteps = wakeDevices.size() + targets.size() + 1;
                AtomicInteger stepsCount = new AtomicInteger();
                wakeUpDevices(cfg, wakeDevices, dlg, stepsCount, totalSteps);
                Future<?> future = midiDeviceSyncService.recallPatches(targets, target -> {
                    int step = stepsCount.incrementAndGet();
                    double progress = (double) step / totalSteps;
                    dlg.updateProgress(progress, "'%s' on '%s' ...".formatted(target.patch()
                            .getName(), target.device()
                            .getDeviceName()));
                }, cancelNotifier);
                future.get();
            } catch (InterruptedException e) {
                Thread.currentThread()
                        .interrupt();
                log.warn("Total recall interrupted");
            } catch (ExecutionException e) {
                log.error("Unexpected error during total recall", e.getCause());
            } catch (CancellationException e) {
                log.warn("Cancelled by user");
            }
            dlg.updateProgress(1, "Done");
            dlg.sleep(3000);
            return null;
        });
        dlg.runLongTaskWithDialog(dlg, longWork);
    }

    private void showFirstLaunchMessage() {
        GenericDialogController.info("First Launch", """
                This is the first time you run this application.
                There is no device enabled yet in your library.
                You need to assign MIDI Ports to devices you want to use.
                Then they will appear in the list.
                """);
    }

    private List<String> findDevicesToWake(ProjectConfiguration cfg, List<String> deviceNames) {
        return deviceNames.stream()
                .distinct()
                .filter(deviceName -> cfg.getMidiDeviceLibrary()
                        .getDevice(deviceName)
                        .map(MidiDeviceDefinition::isWakeUpMidiInterface)
                        .orElse(false))
                .toList();
    }

    private void wakeUpDevices(ProjectConfiguration cfg, List<String> wakeDevices, ProgressDialogController dlg,
                               AtomicInteger stepsCount, int totalSteps) {
        if (wakeDevices.isEmpty()) {
            return;
        }
        dlg.updateProgress(0, "Wake up MIDI out devices with ActiveSensing...");
        wakeDevices.parallelStream()
                .forEach(deviceName -> {
                    executeOnDeviceOutput(cfg, deviceName, out -> {
                        log.info("Wake up device '{}' on MIDI port '{}'", deviceName, out.getName());
                        out.sleep(WAKE_UP_DURATION_MS);
                    });
                    double currentTotal = (double) stepsCount.incrementAndGet() / totalSteps;
                    dlg.updateProgress(currentTotal);
                });
    }

    public void updateDeviceStateOutputMidiPort(MidiDeviceDefinition device, DeviceState deviceState) {
        String outputPortName = device.getOutputMidiDevice();
        if (outputPortName == null || outputPortName.isBlank()) {
            deviceState.setMidiOutPort(null);
            return;
        }
        var portsManager = configurationService.getProjectConfiguration()
                .getMidiPortsManager();
        var port = portsManager.getOutput(outputPortName)
                .orElse(null);
        if (port == null) {
            // The device is currently unplugged: drop the stale or missing port reference.
            deviceState.setMidiOutPort(null);
            return;
        }
        try {
            if (deviceState.getMidiOutPort() != port || !port.isOpen()) {
                port.open();
            }
            deviceState.setMidiOutPort(port);
        } catch (MidiError e) {
            log.error("Unable to open device {}", outputPortName, e);
            deviceState.setMidiOutPort(null);
        }
    }

    /**
     * Rebind the output port cached by every device state to the current port instances.
     * A device that was unplugged at startup gets its port when it appears in a later scan;
     * a device that disappeared loses its stale port reference.
     */
    public void refreshDeviceStateOutputMidiPorts() {
        if (model.getDeviceStates()
                .isEmpty()) {
            return;
        }
        var library = configurationService.getProjectConfiguration()
                .getMidiDeviceLibrary();
        model.getDeviceStates()
                .forEach((deviceStateId, state) -> {
                    var device = library.getDevice(deviceStateId.getName())
                            .orElse(null);
                    if (device == null) {
                        log.warn("No device definition found for state '{}'", deviceStateId);
                        state.setMidiOutPort(null);
                    } else {
                        updateDeviceStateOutputMidiPort(device, state);
                    }
                });
    }

    private MidiDeviceDefinition getMidiDeviceDefinition(DeviceStateId id) {
        return configurationService.getProjectConfiguration()
                .getMidiDeviceLibrary()
                .getDevice(id.getName())
                .orElseThrow(() -> new MidiConfigError("Device %s not defined".formatted(id.getName())));
    }

    private void executeOnDeviceOutput(ProjectConfiguration cfg, String deviceName, Consumer<MidiOutPort> fct) {
        var device = cfg.getMidiDeviceLibrary()
                .getDevice(deviceName)
                .orElseThrow();
        cfg.getMidiPortsManager()
                .getOutput(device.getOutputMidiDevice())
                .ifPresent(out -> {
                    try (out) {
                        out.open();
                        fct.accept(out);
                    } catch (MidiError e) {
                        log.error("Unexpected error wakening device {}", device.getDeviceName(), e);
                    }
                });
    }

    private List<MidiPresetCategory> getModeCategories(MidiDeviceMode mode, int channel) {

        if (mode.getSubBanks() != null && mode.getSubBanks()
                .getChannels()
                .contains(channel)) {
            mode = mode.getSubBanks()
                    .getMode();
        }
        return mode.getCategories()
                .stream()
                .sorted(Comparator.comparing(MidiPresetCategory::name))
                .toList();
    }

    private MidiDeviceDefinition getSelectedDevice() {
        return getMidiDeviceDefinition(model.getCurrentDeviceState()
                .getId());
    }

    /**
     * When possible we replace the MIDI port name by a known device
     */
    private List<String> buildMidiInPortsList() {
        var cfg = configurationService.getProjectConfiguration();
        List<String> list = MidiInputs.labels(cfg);
        log.info("Rebuild MIDI IN ports and device list: {}", String.join(",", list));
        return list;
    }

    /**
     * When possible we replace the MIDI port name by a known device
     */
    private List<String> buildMidiThruPortsList() {
        var cfg = configurationService.getProjectConfiguration();
        var list = cfg.getMidiPortsManager()
                .getOutputs()
                .stream()
                .map(port -> {
                    for (var device : cfg.getMidiDeviceLibrary()
                            .getDevices()
                            .values()) {
                        if (port.getName()
                                .equals(device.getOutputMidiDevice())) {
                            return device.getDeviceName();
                        }
                    }
                    return port.getName();
                })
                .sorted()
                .collect(Collectors.toList());
        log.info("Rebuild MIDI OUT ports and device list: {}", String.join(",", list));
        list.addFirst("");
        return list;
    }

    private List<String> buildDeviceList() {
        var cfg = configurationService.getProjectConfiguration();
        return cfg.getMidiDeviceLibrary()
                .getDevices()
                .values()
                .stream()
                .filter(d -> {
                    try {
                        return d.getOutputMidiDevice() != null && !d.getOutputMidiDevice()
                                .isEmpty() && cfg.getMidiPortsManager()
                                .getOutput(d.getOutputMidiDevice())
                                .isPresent();
                    } catch (MidiError e) {
                        log.error("Unexpected error on device {}. Disabled.", d.getDeviceName(), e);
                        return false;
                    }
                })
                .map(MidiDeviceDefinition::getDeviceName)
                .sorted()
                .toList();
    }

    /**
     * Create a new device state id and its state
     * <p>This method is called in two cases</p>
     * <lu>
     * <li>When the user select a device mode for the first time</li>
     * <li>When the user select a device for the first time: in this case 'defaultModeName' is null</li>
     * </lu>
     * <p>Under the hood, {@link MainModel#getDeviceStates()} will be updated</p>
     */
    private DeviceStateId forgeDefaultDeviceStateId(MidiDeviceDefinition device, String defaultModeName) {
        String deviceName = device.getDeviceName();
        // id can be null if no modes are defined (DAW device typically)
        final DeviceStateId id = device.getDeviceModes()
                .values()
                .stream()
                .filter(mode -> defaultModeName == null || mode.getName()
                        .equals(defaultModeName))
                .findFirst()
                .map(MidiDeviceMode::getName)
                .map(modeName -> new DeviceStateId(deviceName, modeName, 0))
                .orElse(null);
        if (id != null) {
            initDeviceStateFromConfig(id, null);
        }
        return id;
    }

    /**
     * When the user select a device mode:
     * <ul>
     *     <li>It is the technical equivalent to select the state id "device,mode,channel 0"</li>
     *     <li>If this state is not yet in the map {@link MainModel#getDeviceStates()}, it is created and added</li>
     * </ul>
     */
    private DeviceStateId getOrCreateDeviceStateId(MidiDeviceDefinition device, String modeName) {
        var id = new DeviceStateId(device.getDeviceName(), modeName, 0);
        if (!model.getDeviceStates()
                .containsKey(id)) {
            return forgeDefaultDeviceStateId(device, modeName);
        } else {
            return id;
        }
    }

    /**
     * Restore the current observable state from one in the map {@link MainModel#getDeviceStates()}
     *
     * @param id key of the state in the map
     */
    private void refreshCurrentDeviceState(DeviceStateId id) {
        log.info("refreshCurrentDeviceState {}", Optional.ofNullable(id)
                .map(DeviceStateId::toString)
                .orElse("null"));
        if (id == null) {
            // device without modes, so no id, we empty everything
            model.setModeCategories(List.of());
            model.setModeBanks(List.of());
            model.setModeChannels(List.of());
            model.setCurrentDeviceState(null);
        } else {
            var device = getMidiDeviceDefinition(id);

            DeviceState deviceState = model.getDeviceStates()
                    .get(id);

            // update the view with it
            refreshCurrentDeviceState(deviceState);
            refreshModeProperties(device, deviceState);
        }
    }

    /**
     * for a given device, we reset the previous "lastUsed" and set it to the new state
     */
    private void updateLastUsed(MainModel model, DeviceState newState) {

        model.getDeviceStates()
                .values()
                .stream()
                .filter(s -> s.getId()
                        .getName()
                        .equals(newState.getId()
                                .getName()))
                .forEach(s -> s.setLastUsed(false));
        newState.setLastUsed(true);
        dumpStates();
    }

    /**
     * Log the content of the unobservable states in the map {@link MainModel#getDeviceStates()}
     */
    private void dumpStates() {
        model.getDeviceStates()
                .values()
                .stream()
                .sorted(Comparator.comparing((DeviceState s) -> s.getId()
                                .getName())
                        .thenComparingInt(s -> s.getId()
                                .getChannel()))

                .forEach(
                        (source) -> log.info("         {} lastUsed: '{}' command '{}' categories '{}' patch '{}'",
                                "%40s".formatted((source.isLastUsed() ? "->" : "  ") + source.getId()),
                                source.isLastUsed(),
                                source.getSelectedBankNames(),
                                source.getCurrentSelectedCategories(),
                                source.getCurrentPatch()
                        ));
    }

    /**
     * Restore the UI with a given device state
     *
     * @param newState a state from the map {@link MainModel#getDeviceStates()}
     */
    private void refreshCurrentDeviceState(DeviceState newState) {
        log.info("---------------------------------------------------------------------------------");
        log.info("Switch to {} lastUsed '{}' command '{}' categories '{}' patch '{}'", newState.getId(),
                newState.isLastUsed(),
                newState.getSelectedBankNames(), newState.getCurrentSelectedCategories(), newState.getCurrentPatch());
        updateLastUsed(model, newState);
        model.setCurrentDeviceState(newState);
    }

    /**
     * Peek the latest used state id or create a new one if needed
     * <p>Typically if the user was working on channel 4, we try to get back to this state</p>
     *
     * @param device currently selected device
     */
    private DeviceStateId getLastUsedDeviceStateId(MidiDeviceDefinition device) {
        String deviceName = device.getDeviceName();
        var lastUsedState = model.getDeviceStates()
                .values()
                .stream()
                .filter(s -> s.getId()
                        .getName()
                        .equals(deviceName) && s.isLastUsed())
                .findFirst()
                .orElse(null);
        if (lastUsedState == null) {
            return forgeDefaultDeviceStateId(device, null);
        } else {
            return lastUsedState.getId();
        }
    }

    /**
     * Note: it is perfectly possible to have no modes for a device (DAW device for instance)
     */
    private void refreshDeviceModes(MidiDeviceDefinition device) {
        log.info("refreshDeviceModes for device {}", device.getDeviceName());
        var modes = device.getDeviceModes()
                .keySet()
                .stream()
                .sorted()
                .toList();
        model.setDeviceModes(modes);
    }
}
