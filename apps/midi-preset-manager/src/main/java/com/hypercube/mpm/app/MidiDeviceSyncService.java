package com.hypercube.mpm.app;

import com.hypercube.mpm.model.Patch;
import com.hypercube.workshop.midiworkshop.api.ports.local.out.MidiOutPort;
import com.hypercube.workshop.midiworkshop.api.presets.MidiBankFormat;
import com.hypercube.workshop.midiworkshop.api.presets.MidiPreset;
import com.hypercube.workshop.midiworkshop.api.presets.MidiPresetBuilder;
import com.hypercube.workshop.midiworkshop.api.sysex.library.device.MidiDeviceBank;
import com.hypercube.workshop.midiworkshop.api.sysex.library.device.MidiDeviceDefinition;
import com.hypercube.workshop.midiworkshop.api.sysex.library.device.MidiDeviceMode;
import com.hypercube.workshop.midiworkshop.api.sysex.library.io.MidiDeviceRequester;
import com.hypercube.workshop.midiworkshop.api.sysex.macro.CommandCall;
import com.hypercube.workshop.midiworkshop.api.thread.CancelNotifier;
import jakarta.annotation.PreDestroy;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CancellationException;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Consumer;
import java.util.stream.Collectors;

/**
 * Applies patches to the hardware devices on a dedicated worker.
 * <p>Mode changes are sent only when the mode currently active on the device differs from the
 * patch mode. Every interactive selection supersedes the previous pending selection on the same
 * device (last click wins). UI state is never modified by this service.</p>
 */
@Service
@Slf4j
public class MidiDeviceSyncService {
    public record PatchTarget(MidiDeviceDefinition device, Patch patch, MidiOutPort port) {
    }

    private final MidiDeviceRequester midiDeviceRequester;
    private final ExecutorService executor;
    /**
     * Mode currently active on each device according to the commands sent by MPM.
     * Only accessed by the synchronization worker.
     */
    private final Map<String, String> actualDeviceModes = new HashMap<>();
    /**
     * Generation of the latest interactive selection per device.
     */
    private final Map<String, Long> latestSelections = new ConcurrentHashMap<>();
    /**
     * Pending/future interactive selections per device, guarded by this.
     */
    private final Map<String, Future<?>> inFlightSelections = new HashMap<>();
    private final AtomicLong selectionSequence = new AtomicLong();

    public MidiDeviceSyncService(MidiDeviceRequester midiDeviceRequester) {
        this.midiDeviceRequester = midiDeviceRequester;
        this.executor = Executors.newSingleThreadExecutor(runnable -> {
            Thread thread = new Thread(runnable, "mpm-midi-sync");
            thread.setDaemon(true);
            return thread;
        });
    }

    @PreDestroy
    public void shutdown() {
        executor.shutdownNow();
    }

    /**
     * Schedule an interactive patch selection. Any previous pending selection for the same
     * device is superseded.
     */
    public synchronized Future<?> selectPatch(MidiDeviceDefinition device, Patch patch, MidiOutPort port) {
        String deviceName = device.getDeviceName();
        long generation = selectionSequence.incrementAndGet();
        latestSelections.put(deviceName, generation);
        Future<?> previous = inFlightSelections.get(deviceName);
        if (previous != null) {
            previous.cancel(true);
        }
        Future<?> task = executor.submit(() -> runInteractiveSelection(new PatchTarget(device, patch, port), deviceName, generation));
        inFlightSelections.put(deviceName, task);
        return task;
    }

    /**
     * Schedule a batch of patch applications (total recall). Targets are applied sequentially
     * in the given order on the same worker as interactive selections.
     */
    public Future<?> recallPatches(List<PatchTarget> targets, Consumer<PatchTarget> beforeTarget, CancelNotifier cancelNotifier) {
        return executor.submit(() -> {
            try {
                for (PatchTarget target : targets) {
                    checkCancel(cancelNotifier);
                    if (Thread.currentThread()
                            .isInterrupted()) {
                        throw new CancellationException();
                    }
                    if (beforeTarget != null) {
                        beforeTarget.accept(target);
                    }
                    try {
                        applyPatchNow(target, null, 0, cancelNotifier);
                    } catch (CancellationException e) {
                        throw e;
                    } catch (RuntimeException e) {
                        log.error("Unable to recall patch '{}' on '{}'", target.patch()
                                .getName(), target.device()
                                .getDeviceName(), e);
                    }
                }
            } catch (CancellationException e) {
                log.warn("Recall cancelled by user");
            } finally {
                // Clear an interrupt flag that could come from a cancelled selection
                Thread.interrupted();
            }
        });
    }

    private void runInteractiveSelection(PatchTarget target, String deviceName, long generation) {
        try {
            checkSelection(deviceName, generation);
            applyPatchNow(target, deviceName, generation, null);
        } catch (StaleSelectionException e) {
            log.info("Discard stale patch selection '{}' on '{}'", target.patch()
                    .getName(), deviceName);
        } catch (CancellationException e) {
            log.info("Patch selection '{}' on '{}' cancelled", target.patch()
                    .getName(), deviceName);
        } catch (RuntimeException e) {
            if (!isLatest(deviceName, generation)) {
                log.info("Discard interrupted stale patch selection '{}' on '{}'", target.patch()
                        .getName(), deviceName);
            } else {
                log.error("Unable to apply patch '{}' on '{}'", target.patch()
                        .getName(), deviceName, e);
            }
        } finally {
            Thread.interrupted();
        }
    }

    private void applyPatchNow(PatchTarget target, String selectionDeviceName, long generation, CancelNotifier cancelNotifier) {
        MidiDeviceDefinition device = target.device();
        Patch patch = target.patch();
        MidiOutPort port = target.port();
        if (patch == null) {
            return;
        }
        if (port == null) {
            log.error("Unable to apply patch '{}', port not set for device {}", patch.getName(), device.getDeviceName());
            return;
        }
        if (!port.isOpen()) {
            log.error("Unable to apply patch '{}', port not open: {} for device {}", patch.getName(), port.getName(), device.getDeviceName());
            return;
        }
        checkSelection(selectionDeviceName, generation);
        checkCancel(cancelNotifier);
        ensureMode(device, patch.getMode(), port, selectionDeviceName, generation, cancelNotifier);
        checkSelection(selectionDeviceName, generation);
        checkCancel(cancelNotifier);
        sendPresetChangeHook(device, patch, port, true);
        checkSelection(selectionDeviceName, generation);
        checkCancel(cancelNotifier);
        log.info("Send patch '{}' to '{}' on channel {} via MIDI port '{}'", patch.getName(),
                patch.getDevice(), patch.getChannel(), port.getName());
        sendPatch(patch, device, port);
        sendPresetChangeHook(device, patch, port, false);
    }

    private void sendPresetChangeHook(MidiDeviceDefinition device, Patch patch, MidiOutPort port, boolean before) {
        String command = presetChangeHook(device, patch, before);
        if (command == null || command.isBlank()) {
            return;
        }
        log.info("Send {} preset change command '{}' on device '{}' via MIDI port '{}'",
                before ? "pre" : "post", command, device.getDeviceName(), port.getName());
        midiDeviceRequester.updateDevice(device, null, port, CommandCall.parse(device.getDefinitionFile(), device, command));
    }

    private String presetChangeHook(MidiDeviceDefinition device, Patch patch, boolean before) {
        if (patch.getMode() == null) {
            return null;
        }
        MidiDeviceMode mode = device.getDeviceModes()
                .get(patch.getMode());
        if (mode == null) {
            return null;
        }
        MidiDeviceBank bank = findBank(mode, patch);
        String bankHook = bank == null ? null : before ? bank.getPrePresetChange() : bank.getPostPresetChange();
        if (bankHook != null && !bankHook.isBlank()) {
            return bankHook;
        }
        String modeHook = before ? mode.getPrePresetChange() : mode.getPostPresetChange();
        return modeHook == null || modeHook.isBlank() ? null : modeHook;
    }

    private MidiDeviceBank findBank(MidiDeviceMode mode, Patch patch) {
        if (patch.getBank() == null) {
            return null;
        }
        Integer channel = patch.getChannel();
        return (channel == null ? mode.findBank(patch.getBank()) : mode.getBank(patch.getBank(), channel))
                .orElse(null);
    }

    private void ensureMode(MidiDeviceDefinition device, String targetModeName, MidiOutPort port,
                            String selectionDeviceName, long generation, CancelNotifier cancelNotifier) {
        if (targetModeName == null || targetModeName.isEmpty()) {
            return;
        }
        String deviceName = device.getDeviceName();
        if (targetModeName.equals(actualDeviceModes.get(deviceName))) {
            log.info("Already in mode '{}' on device '{}' via MIDI port '{}'", targetModeName, deviceName, port.getName());
            return;
        }
        MidiDeviceMode midiDeviceMode = device.getDeviceModes()
                .get(targetModeName);
        if (midiDeviceMode == null) {
            log.error("Unknown mode '{}' for device '{}'", targetModeName, deviceName);
            return;
        }
        String modeCommand = midiDeviceMode.getCommand();
        if (modeCommand == null) {
            return;
        }
        checkSelection(selectionDeviceName, generation);
        checkCancel(cancelNotifier);
        log.info("Switch to mode '{}' on device '{}' via MIDI port '{}'", targetModeName, deviceName, port.getName());
        midiDeviceRequester.updateDevice(device, null, port, CommandCall.parse(device.getDefinitionFile(), device, modeCommand));
        port.sleep(device.getModeLoadTimeMs());
        actualDeviceModes.put(deviceName, targetModeName);
        checkSelection(selectionDeviceName, generation);
        checkCancel(cancelNotifier);
    }

    private void checkSelection(String deviceName, long generation) {
        if (deviceName != null && !isLatest(deviceName, generation)) {
            throw new StaleSelectionException();
        }
    }

    private boolean isLatest(String deviceName, long generation) {
        return Objects.equals(latestSelections.get(deviceName), generation);
    }

    private void checkCancel(CancelNotifier cancelNotifier) {
        if (cancelNotifier != null) {
            cancelNotifier.checkIfShouldStop();
        }
    }

    private void sendPatch(Patch selectedPatch, MidiDeviceDefinition device, MidiOutPort port) {
        if (selectedPatch.getFilename() != null) {
            File filename = new File(device.getDefinitionFile()
                    .getParent(), "%s/%s/%s/%s".formatted(selectedPatch.getDevice(), selectedPatch.getMode(), selectedPatch.getBank(), selectedPatch.getFilename()));
            if (filename.exists()) {
                log.info(filename.getAbsolutePath());
                MidiPreset midiPreset = MidiPresetBuilder.fromSysExFile(selectedPatch.getMode(), selectedPatch.getBank(), filename);
                selectEditBuffer(selectedPatch, device, port);
                port.sendPresetChange(midiPreset);
            } else {
                log.error("Patch file no longer exists: {}", filename.getAbsolutePath());
            }
        } else {
            final MidiPreset midiPreset;
            var mode = device.getMode(selectedPatch.getMode())
                    .orElseThrow();
            // A mode can delegate some channels to another mode's banks through sub-banks
            // (e.g. CS2x Performance mode on channels 4-15 uses the XG banks).
            var bank = (selectedPatch.getChannel() == null
                    ? mode.findBank(selectedPatch.getBank())
                    : mode.getBank(selectedPatch.getBank(), selectedPatch.getChannel()))
                    .orElseThrow(() -> new com.hypercube.workshop.midiworkshop.api.errors.MidiConfigError(
                            "Unknown bank '%s' for mode '%s' on device '%s'".formatted(selectedPatch.getBank(), selectedPatch.getMode(), device.getDeviceName())));
            var program = Integer.parseInt(selectedPatch.getCommand(), 16) & 0x7F;
            int zeroBasedChannel = selectedPatch.getChannel() == null ? bank.getZeroBasedChannel() : selectedPatch.getChannel();
            midiPreset = MidiPresetBuilder.parse(device, mode, bank, program, zeroBasedChannel);
            port.sendPresetChange(midiPreset);
        }
    }

    private List<Integer> forgeCommand(MidiBankFormat presetFormat, String hexString) {
        if (hexString == null || hexString.isEmpty()) {
            return Collections.emptyList();
        }

        if (hexString.length() % 2 != 0) {
            log.warn("Can't forge bytes due to impair length: '{}'", hexString);
            return Collections.emptyList();
        }

        List<Integer> byteValues = new ArrayList<>();
        for (int i = 0; i < hexString.length(); i += 2) {
            String byteStr = hexString.substring(i, i + 2);
            int byteValue = Integer.parseInt(byteStr, 16);
            byteValues.add(byteValue);
        }
        int expectedSize = switch (presetFormat) {
            case NO_BANK_PRG, SYSEX_PRG -> 1;
            case BANK_MSB_PRG, BANK_LSB_PRG, BANK_PRG_PRG -> 2;
            case BANK_MSB_LSB_PRG -> 3;
            case SYSEX -> 0;
        };
        if (byteValues.size() != expectedSize) {
            throw new com.hypercube.workshop.midiworkshop.api.errors.MidiConfigError("Unexpected command size given preset format '%s' for patch '%s', expected %d digits, got %d".formatted(presetFormat, hexString, expectedSize, byteValues.size()));
        }
        return byteValues;
    }

    /**
     * Some devices need to first select a factory patch before sending a SysEx Edit Buffer update
     */
    private void selectEditBuffer(Patch selectedPatch, MidiDeviceDefinition device, MidiOutPort port) {
        if (selectedPatch.getCommand() != null) {
            List<Integer> digits = forgeCommand(device.getPresetFormat(), selectedPatch.getCommand());
            int channel = selectedPatch.getChannel();
            log.info("Select Edit Buffer on channel %d with preset format %s: %s".formatted(channel, device.getPresetFormat(), digits.stream()
                    .map("$%02X"::formatted)
                    .collect(Collectors.joining(","))));
            switch (device.getPresetFormat()) {
                case NO_BANK_PRG -> port.sendProgramChange(channel, digits.getLast());
                case BANK_MSB_PRG -> {
                    port.sendBankMSB(channel, digits.getFirst());
                    port.sendProgramChange(channel, digits.getLast());
                }
                case BANK_LSB_PRG -> {
                    port.sendBankLSB(channel, digits.getFirst());
                    port.sendProgramChange(channel, digits.getLast());
                }
                case BANK_MSB_LSB_PRG -> {
                    port.sendBankMSB(channel, digits.getFirst());
                    port.sendBankLSB(channel, digits.get(1));
                    port.sendProgramChange(channel, digits.getLast());
                }
                case BANK_PRG_PRG -> {
                    port.sendProgramChange(channel, digits.getFirst());
                    port.sendProgramChange(channel, digits.getLast());
                }
            }
        }
    }

    private static class StaleSelectionException extends RuntimeException {
    }
}
