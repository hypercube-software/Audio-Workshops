package com.hypercube.workshop.midiworkshop.api;

import com.hypercube.workshop.midiworkshop.api.errors.MidiError;
import com.hypercube.workshop.midiworkshop.api.ports.AbstractMidiDevice;
import com.hypercube.workshop.midiworkshop.api.ports.local.in.HardwareMidiInPort;
import com.hypercube.workshop.midiworkshop.api.ports.local.in.MidiInPort;
import com.hypercube.workshop.midiworkshop.api.ports.local.in.MultiMidiInPort;
import com.hypercube.workshop.midiworkshop.api.ports.local.out.HardwareMidiOutPort;
import com.hypercube.workshop.midiworkshop.api.ports.local.out.MidiOutPort;
import com.hypercube.workshop.midiworkshop.api.ports.remote.client.NetworkMidiInPort;
import com.hypercube.workshop.midiworkshop.api.ports.remote.client.NetworkMidiOutPort;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.sound.midi.*;
import java.util.*;

/**
 * Since this framework introduce Network Midi devices, Java API knows nothing about them
 * <p>Refreshing the list of devices is a little bit tricky because of that</p>
 */
@Slf4j
@Getter
@Service
public class MidiPortsManager {
    /**
     * This list include real hardware input devices and network ones
     */
    private final List<MidiInPort> inputs = new ArrayList<>();
    /**
     * This list include real hardware output devices and network ones
     */
    private final List<MidiOutPort> outputs = new ArrayList<>();

    public static boolean isJdkVersionAtLeast(int requiredMajorVersion) {
        String javaVersion = System.getProperty("java.version");

        // Before JDK 9
        if (javaVersion.startsWith("1.")) {
            try {
                int majorVersion = Integer.parseInt(javaVersion.substring(2, 3));
                return majorVersion >= requiredMajorVersion;
            } catch (NumberFormatException e) {
                return false;
            }
        } else {
            // JDK9+
            try {
                String[] parts = javaVersion.split("\\.");
                int majorVersion = Integer.parseInt(parts[0]);
                return majorVersion >= requiredMajorVersion;
            } catch (NumberFormatException e) {
                return false;
            }
        }
    }

    /**
     * Changes detected when the hardware MIDI ports are scanned again.
     * <p>Hardware port wrappers are recreated on every scan so a device unplugged and plugged back
     * with the same name gets a fresh {@link MidiDevice} handle. Consequently, a port present both
     * before and after the scan is reported in {@code replaced...} with its new instance.</p>
     */
    public record PortsScan(List<MidiInPort> addedInputs, List<MidiInPort> removedInputs, List<MidiInPort> replacedInputs,
                            List<MidiOutPort> addedOutputs, List<MidiOutPort> removedOutputs, List<MidiOutPort> replacedOutputs) {
        public boolean hasChanges() {
            return !addedInputs.isEmpty() || !removedInputs.isEmpty() || !replacedInputs.isEmpty()
                    || !addedOutputs.isEmpty() || !removedOutputs.isEmpty() || !replacedOutputs.isEmpty();
        }
    }

    /**
     * Refresh the list of devices given the list of hardware devices provided by Java API.
     * <ul>
     *     <li>Network devices are untouched</li>
     *     <li>Unchanged hardware port wrappers are kept open</li>
     *     <li>New hardware devices are added, removed ones are closed and dropped</li>
     * </ul>
     * This method refreshes {@link #inputs} and {@link #outputs} and reports the changes.
     */
    public PortsScan collectHardwareDevices() {
        return scanHardwareDevices(false);
    }

    /**
     * Explicit user rescan: like {@link #collectHardwareDevices()} but every hardware port wrapper
     * is recreated from a fresh {@link MidiDevice}, so a device unplugged and plugged back with the
     * same port name gets a live handle.
     */
    public PortsScan rescanHardwareDevices() {
        return scanHardwareDevices(true);
    }

    private PortsScan scanHardwareDevices(boolean recreateHardwareHandles) {
        if (!isJdkVersionAtLeast(23)) {
            log.error("===================================================================================================");
            log.error("Your JDK is too old and contains serious MIDI bugs, please upgrade to 23+. Current version is: " + System.getProperty("java.version"));
            log.error("===================================================================================================");
        }
        List<MidiDevice> scannedDevices = new ArrayList<>();
        for (MidiDevice.Info info : MidiSystem.getMidiDeviceInfo()) {
            try {
                MidiDevice device = MidiSystem.getMidiDevice(info);
                if (!(device instanceof Sequencer) && !(device instanceof Synthesizer)) {
                    scannedDevices.add(device);
                }
            } catch (MidiUnavailableException e) {
                log.error("Port {} is not available", info.getDescription());
            }
        }
        return recreateHardwareHandles ? refreshHardwareDevices(scannedDevices) : updateHardwareDevices(scannedDevices);
    }

    /**
     * Keep unchanged hardware wrappers, add the new devices and remove the disappeared ones.
     */
    private PortsScan updateHardwareDevices(List<MidiDevice> scannedDevices) {
        List<MidiInPort> addedInputs = new ArrayList<>();
        List<MidiOutPort> addedOutputs = new ArrayList<>();
        Set<String> actualInputs = new HashSet<>();
        Set<String> actualOutputs = new HashSet<>();
        boolean firstScan = inputs.isEmpty() && outputs.isEmpty();
        for (MidiDevice device : scannedDevices) {
            String deviceName = device.getDeviceInfo()
                    .getName();
            if (device.getMaxReceivers() > 0 || device.getMaxReceivers() == -1) {
                actualOutputs.add(deviceName);
                if (getOutput(deviceName).isEmpty()) {
                    if (!firstScan) {
                        log.info("New output MIDI device detected: {}", deviceName);
                    }
                    HardwareMidiOutPort port = new HardwareMidiOutPort(device);
                    outputs.add(port);
                    addedOutputs.add(port);
                }
            }
            if (device.getMaxTransmitters() > 0 || device.getMaxTransmitters() == -1) {
                actualInputs.add(deviceName);
                if (getInput(deviceName).isEmpty()) {
                    if (!firstScan) {
                        log.info("New input MIDI device detected: {}", deviceName);
                    }
                    HardwareMidiInPort port = new HardwareMidiInPort(device);
                    inputs.add(port);
                    addedInputs.add(port);
                }
            }
        }
        List<MidiInPort> removedInputs = new ArrayList<>();
        for (MidiInPort port : List.copyOf(inputs)) {
            if (!(port instanceof NetworkMidiInPort) && !actualInputs.contains(port.getName())) {
                log.info("Input MIDI device removed: {}", port.getName());
                forceClose(port);
                inputs.remove(port);
                removedInputs.add(port);
            }
        }
        List<MidiOutPort> removedOutputs = new ArrayList<>();
        for (MidiOutPort port : List.copyOf(outputs)) {
            if (!(port instanceof NetworkMidiOutPort) && !actualOutputs.contains(port.getName())) {
                log.info("Output MIDI device removed: {}", port.getName());
                forceClose(port);
                outputs.remove(port);
                removedOutputs.add(port);
            }
        }
        sortDevices();
        return new PortsScan(List.copyOf(addedInputs), List.copyOf(removedInputs), List.of(),
                List.copyOf(addedOutputs), List.copyOf(removedOutputs), List.of());
    }

    /**
     * Replace every hardware port by a fresh wrapper built from the scanned devices.
     * <p>Package-private so the scan logic can be tested without a real MIDI provider.</p>
     */
    PortsScan refreshHardwareDevices(List<MidiDevice> scannedDevices) {
        List<MidiInPort> oldHardwareInputs = inputs.stream()
                .filter(port -> !(port instanceof NetworkMidiInPort))
                .toList();
        List<MidiOutPort> oldHardwareOutputs = outputs.stream()
                .filter(port -> !(port instanceof NetworkMidiOutPort))
                .toList();
        Map<String, MidiInPort> oldInputsByName = new HashMap<>();
        oldHardwareInputs.forEach(port -> oldInputsByName.put(port.getName(), port));
        Map<String, MidiOutPort> oldOutputsByName = new HashMap<>();
        oldHardwareOutputs.forEach(port -> oldOutputsByName.put(port.getName(), port));

        List<MidiInPort> scannedInputs = new ArrayList<>();
        List<MidiOutPort> scannedOutputs = new ArrayList<>();
        Set<String> inputNames = new HashSet<>();
        Set<String> outputNames = new HashSet<>();
        for (MidiDevice device : scannedDevices) {
            String deviceName = device.getDeviceInfo()
                    .getName();
            if ((device.getMaxReceivers() > 0 || device.getMaxReceivers() == -1) && outputNames.add(deviceName)) {
                scannedOutputs.add(new HardwareMidiOutPort(device));
            }
            if ((device.getMaxTransmitters() > 0 || device.getMaxTransmitters() == -1) && inputNames.add(deviceName)) {
                scannedInputs.add(new HardwareMidiInPort(device));
            }
        }

        // Close the old wrappers before swapping them: a quick unplug/replug with the same port
        // name would otherwise keep a stale MidiDevice handle alive.
        oldHardwareInputs.forEach(this::forceClose);
        oldHardwareOutputs.forEach(this::forceClose);
        inputs.removeAll(oldHardwareInputs);
        outputs.removeAll(oldHardwareOutputs);
        inputs.addAll(scannedInputs);
        outputs.addAll(scannedOutputs);
        sortDevices();

        Map<String, MidiInPort> newInputsByName = new HashMap<>();
        scannedInputs.forEach(port -> newInputsByName.put(port.getName(), port));
        Map<String, MidiOutPort> newOutputsByName = new HashMap<>();
        scannedOutputs.forEach(port -> newOutputsByName.put(port.getName(), port));

        List<MidiInPort> addedInputs = new ArrayList<>();
        List<MidiInPort> removedInputs = new ArrayList<>();
        List<MidiInPort> replacedInputs = new ArrayList<>();
        for (MidiInPort port : scannedInputs) {
            MidiInPort previous = oldInputsByName.get(port.getName());
            if (previous == null) {
                addedInputs.add(port);
                log.info("New input MIDI device detected: {}", port.getName());
            } else if (previous != port) {
                replacedInputs.add(port);
            }
        }
        for (MidiInPort port : oldHardwareInputs) {
            if (!newInputsByName.containsKey(port.getName())) {
                removedInputs.add(port);
                log.info("Input MIDI device removed: {}", port.getName());
            }
        }
        List<MidiOutPort> addedOutputs = new ArrayList<>();
        List<MidiOutPort> removedOutputs = new ArrayList<>();
        List<MidiOutPort> replacedOutputs = new ArrayList<>();
        for (MidiOutPort port : scannedOutputs) {
            MidiOutPort previous = oldOutputsByName.get(port.getName());
            if (previous == null) {
                addedOutputs.add(port);
                log.info("New output MIDI device detected: {}", port.getName());
            } else if (previous != port) {
                replacedOutputs.add(port);
            }
        }
        for (MidiOutPort port : oldHardwareOutputs) {
            if (!newOutputsByName.containsKey(port.getName())) {
                removedOutputs.add(port);
                log.info("Output MIDI device removed: {}", port.getName());
            }
        }
        return new PortsScan(List.copyOf(addedInputs), List.copyOf(removedInputs), List.copyOf(replacedInputs),
                List.copyOf(addedOutputs), List.copyOf(removedOutputs), List.copyOf(replacedOutputs));
    }

    private void forceClose(AbstractMidiDevice port) {
        int count = port.getOpenCount();
        for (int i = 0; i < count; i++) {
            try {
                port.close();
            } catch (RuntimeException e) {
                log.warn("Unable to close MIDI port '{}'", port.getName(), e);
                break;
            }
        }
    }

    public Optional<MidiInPort> getInput(String name) {
        if (name == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(getInputs().stream()
                .filter(d -> d.getName()
                        .equals(name))
                .findFirst()
                .orElseGet(() -> {
                    if (NetworkMidiOutPort.isRemoteAddress(name)) {
                        return getOutput(name).map(o -> {
                                    NetworkMidiOutPort networkMidiOutPort = (NetworkMidiOutPort) o;
                                    if (!networkMidiOutPort.isOpen()) {
                                        networkMidiOutPort.open();
                                    }
                                    var midiInNetworkDevice = networkMidiOutPort.getNetworkMidiInPort();
                                    if (midiInNetworkDevice != null && !inputs.contains(midiInNetworkDevice)) {
                                        inputs.add(midiInNetworkDevice);
                                    }
                                    return midiInNetworkDevice;
                                })
                                .orElse(null);
                    } else {
                        return null;
                    }
                }));
    }

    public Optional<MidiOutPort> getOutput(String name) {
        if (name == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(getOutputs().stream()
                .filter(d -> d.getName()
                        .equals(name))
                .findFirst()
                .orElseGet(() -> {
                    if (NetworkMidiOutPort.isRemoteAddress(name)) {
                        try {
                            NetworkMidiOutPort device = new NetworkMidiOutPort(name);
                            outputs.add(device);
                            return device;
                        } catch (Exception e) {
                            log.error("Invalid network device definition: {}", name, e);
                            return null;
                        }
                    } else {
                        return null;
                    }
                }));
    }

    public MidiOutPort openOutput(String name) {
        MidiOutPort out = getOutput(name).orElseThrow(() -> new MidiError("Output Port '%s' not found".formatted(name)));
        out.open();
        return out;
    }

    /**
     * Close an output port when it is already known and forget it.
     * <p>Unlike {@link #getOutput(String)}, this method never creates a port: it is used when a
     * remote endpoint is removed or when its password changes. The port and its network input are
     * removed from the cached lists so the next opening creates a fresh session with the current
     * credentials.</p>
     */
    public void closeOutput(String name) {
        if (name == null) {
            return;
        }
        outputs.stream()
                .filter(o -> o.getName()
                        .equals(name))
                .findFirst()
                .ifPresent(port -> {
                    if (port instanceof NetworkMidiOutPort networkMidiOutPort) {
                        inputs.remove(networkMidiOutPort.getNetworkMidiInPort());
                    }
                    port.close();
                    outputs.remove(port);
                });
    }

    public MidiInPort openInput(String name) {
        MidiInPort in = getInput(name).orElseThrow(() -> new MidiError("Input Port '%s' not found".formatted(name)));
        in.open();
        return in;
    }

    public MidiInPort openInputs(List<MidiInPort> devices) {
        MidiInPort in = new MultiMidiInPort(devices);
        in.open();
        return in;
    }

    public void listPorts() {
        // List devices for convenience
        log.info("Available MIDI ports:");
        outputs
                .forEach(o -> log.info("OUT:" + o.getName()));
        inputs
                .forEach(o -> log.info("IN :" + o.getName()));

    }

    private void sortDevices() {
        inputs.sort(Comparator.comparing(AbstractMidiDevice::getName));
        outputs.sort(Comparator.comparing(AbstractMidiDevice::getName));
    }

    private void listDevices() {
        inputs.forEach(d -> log.info("INPUT  device {}", d.getName()));
        outputs.forEach(d -> log.info("OUTPUT device {}", d.getName()));
    }

}
