package com.hypercube.mpm.midi;

import com.hypercube.mpm.config.ConfigurationService;
import com.hypercube.mpm.config.ModulationMatrix;
import com.hypercube.mpm.javafx.error.ApplicationError;
import com.hypercube.mpm.midi.group.MidiOutPortGroup;
import com.hypercube.workshop.midiworkshop.api.CustomMidiEvent;
import com.hypercube.workshop.midiworkshop.api.errors.MidiError;
import com.hypercube.workshop.midiworkshop.api.listener.MidiListener;
import com.hypercube.workshop.midiworkshop.api.midi.bandwidth.MidiBandwidthService;
import com.hypercube.workshop.midiworkshop.api.ports.local.in.MidiInPort;
import com.hypercube.workshop.midiworkshop.api.ports.local.out.MidiOutPort;
import com.hypercube.workshop.midiworkshop.api.sysex.library.MidiDeviceLibrary;
import com.hypercube.workshop.midiworkshop.api.sysex.library.device.ControllerValueType;
import com.hypercube.workshop.midiworkshop.api.sysex.library.device.MidiControllerValue;
import com.hypercube.workshop.midiworkshop.api.sysex.library.device.MidiDeviceController;
import com.hypercube.workshop.midiworkshop.api.sysex.library.device.MidiDeviceDefinition;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.sound.midi.InvalidMidiDataException;
import javax.sound.midi.MidiEvent;
import javax.sound.midi.MidiMessage;
import javax.sound.midi.ShortMessage;
import java.io.IOException;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

/**
 * This class is responsible to orchestrate the different MIDI connections inside the application
 * <h3>Midi Routing:</h3>
 * <ul>
 *     <li>We have a main input, the master keyboard</li>
 *     <li>We have a main output, the midi synth we want to play with</li>
 *     <li>We also listen what the midi synth say to notify the GUI (display the CC id of any knob typically)</li>
 *     <li>We also send the midi events to one or more secondary outputs, typically the DAW (to record)</li>
 *     <li>Finally, we also redirect secondary inputs (typically various tracks in the DAW) to the right synth</li>
 * </ul>
 * <h3>Midi CC/NRPN Translation:</h3>
 * All of this go through multiple instances of {@link MidiTransformer} to adapt the controllers events in a right way
 * <lu>
 *     <li><b>What we try to achieve here is to resolve the incompatibilities of various DAWs regarding 14 bits NRPN/CC</b></li>
 *     <li>They just don't know how to display or edit those, so it's better to send 7 bits CC to the DAW only</li>
 *     <li>This class will convert back to the right controller supported by the synth</li>
 *     <li>Of course, we loose precision, but this is better than not being able to edit what we record</li>
 * </lu>
 * <p>The Midi Device Library contains a special device called "DAW", defining which 7 bits CC we use in the DAW
 * <h3>No MIDI Learn:</h3>
 * I strongly believe MIDI learn is a pain in the ass. We don't want that. we want automatic translation based on configuration.
 * This is what we are doing here.
 * <ul>
 *     <li>Automatic controller mapping is based on their name</li>
 *     <li>If a daw uses a 7 bit CC for "Filter Cutoff" and a Novation Submit uses a 14 bit CC for "Filter Cutoff", then an automatic translation will be installed</li>
 *     <li>CC/NRPN ranges are properly scaled using {@link MidiDeviceController#getMinValue()} and {@link MidiDeviceController#getMaxValue()}</li>
 * </ul>
 */
@Service
@Slf4j
public class MidiRouter {
    /**
     * For primary input and secondary inputs towards synths
     * <p>{@link MidiTransformer} are bound to a specific {@link MidiInPort} name
     */
    private final Map<String, MidiTransformer> inputTransformers = new ConcurrentHashMap<>();

    /**
     * Configuration, especially, {@link MidiDeviceLibrary}
     */
    private final ConfigurationService configurationService;
    /**
     * Active DAW input bindings, keyed by the target device name.
     */
    private final Map<String, DawBinding> dawBindings = new ConcurrentHashMap<>();
    /**
     * Input master Keyboard controllers, the map key is the input midi port name
     */
    private final Map<String, RoutingSource> sources = new ConcurrentHashMap<>();
    /**
     * Inputs requested by the user/project, including those whose port is currently unavailable.
     */
    private volatile List<String> desiredMasterInputs = List.of();

    private record DawBinding(MidiDeviceDefinition outputDevice, MidiInPort input, MidiOutPort output, MidiListener listener) {
    }
    private final MidiOutPortGroup devicePassThrough;
    private final MidiOutPortGroup inputsPassThrough;
    /**
     * Applies device bandwidth limits to live controller traffic only.
     */
    private final MidiLiveOutputSender liveOutputSender;
    /**
     * This listener will be set by the GUI to display CC or NRPN identifiers received from the MIDI (it's just informative)
     */
    @Setter
    private MidiTransformerListener controllerMessageListener;
    /**
     * Listeners notified with the source and rescaled target values when a controller mapping is active.
     */
    private final List<Consumer<MidiControllerValueEvent>> controllerValueListeners = new CopyOnWriteArrayList<>();
    /**
     * Listeners notified when a note, controller or active sensing message is received or sent to the main destination.
     */
    private final List<Consumer<MidiActivityEvent>> activityListeners = new CopyOnWriteArrayList<>();

    /**
     * Output to the synth currently used
     */
    private MidiDeviceDefinition mainDestination;

    // As you should know, in JAVA, two method references pointing to the same method are not equals
    // So it is crucial to use the same all the time
    private final MidiListener mainDestinationEventListener = this::onMainDestinationEvent;
    /**
     * {@link MidiInPort} bound to the INPUT of the synth currently used
     */
    private MidiInPort mainDestinationMidiIn;
    /**
     * {@link MidiOutPort} bound to the OUTPUT of the synth currently used (only used to display CC information to the user)
     */
    private MidiOutPort mainDestinationMidiOut;
    /**
     * The user can temporarily disable the output
     */
    private boolean mainDestinationMidiOutMuted;
    /**
     * Override the Midi channel of incoming messages from {@link #mainDestinationMidiIn}
     * <p>Range is [0-15], not [1-16]</p>
     */
    private int outputChannel = 0;
    private final MidiListener mainSourceEventListener = this::onMainSourceEvent;

    public enum MidiActivityDirection {
        IN,
        OUT
    }

    /**
     * Activity on a MIDI input port ({@link MidiActivityDirection#IN}) or on a device routed to its main output
     * ({@link MidiActivityDirection#OUT}). The name is the input port name or the device name.
     * <p>The router only reports {@link MidiActivityDirection#OUT}: the inputs are listened by the listener
     * that reports the activity itself.</p>
     */
    public record MidiActivityEvent(MidiActivityDirection direction, String name) {
    }

    public MidiRouter(ConfigurationService configurationService, MidiBandwidthService bandwidthService) {
        this.configurationService = configurationService;
        this.devicePassThrough = new MidiOutPortGroup(configurationService, "device passthrough", null, null);
        this.inputsPassThrough = new MidiOutPortGroup(configurationService, "inputs passthrough", this::onInputsPassthroughOpen, this::onInputsPassThroughClosed);
        this.liveOutputSender = new MidiLiveOutputSender(bandwidthService);
    }


    /**
     * Changes the MIDI channel of a MidiEvent.
     * System messages (SysEx, Meta) are returned as-is since they don't have channels.
     *
     * @param event      The source MidiEvent
     * @param newChannel The target channel (0-15)
     * @return A new MidiEvent with the updated channel, or the original if not applicable.
     */
    public static CustomMidiEvent enforceMidiChannel(CustomMidiEvent event, int newChannel) {
        if (event == null || event.getMessage() == null) return event;

        MidiMessage message = event.getMessage();
        byte[] data = message.getMessage();

        // Status byte interpretation:
        // 0x80 to 0xEF are channel-based messages.
        // 0xF0 and above are System Messages (No channel).
        int status = data[0] & 0xFF;

        if (status < 0xF0) {
            try {
                int command = status & 0xF0; // Extract the command (e.g., 0x90 for Note On)
                int channel = newChannel & 0x0F; // Ensure channel is within 0-15 range

                ShortMessage newMessage = new ShortMessage();

                // Set message based on existing data length
                if (data.length <= 1) {
                    newMessage.setMessage(command | channel);
                } else if (data.length == 2) {
                    newMessage.setMessage(command | channel, data[1], 0);
                } else {
                    newMessage.setMessage(command | channel, data[1], data[2]);
                }

                return new CustomMidiEvent(new MidiEvent(newMessage, event.getTick()).getMessage());
            } catch (InvalidMidiDataException e) {
                throw new MidiError(e);
            }
        }

        // Return original for SysEx or MetaMessages
        return event;
    }

    /**
     * The GUI run this method on startup
     * <ul>
     *     <li>All devices in the library using "dawMidiDevice" will receive the MIDI traffic from this port</li>
     *     <li>A "special" device called "DAW" (see constant {@link MidiDeviceDefinition#DAW_DEVICE_NAME} defined at the root of the library is used to map controllers</li>
     * </ul>
     * <p>Any CC or NRPN coming from the DAW will be notified to {@link #controllerMessageListener} (it's just informative)</p>
     */
    public void listenDawOutputs() {
        log.info("------------------------------------------------------------------------");
        log.info("Auto-routing DAW outputs to devices:");
        var cfg = configurationService.getProjectConfiguration();
        var library = cfg.getMidiDeviceLibrary();
        var portsManager = cfg.getMidiPortsManager();
        var dawDevice = library.getDevice(MidiDeviceDefinition.DAW_DEVICE_NAME)
                .orElse(null);
        Map<String, DawBinding> desired = new LinkedHashMap<>();
        for (MidiDeviceDefinition outputDevice : library.getDevices()
                .values()) {
            if (outputDevice.getDawMidiDevice() == null || outputDevice.getDawMidiDevice()
                    .isBlank()
                    || outputDevice.getOutputMidiDevice() == null || outputDevice.getOutputMidiDevice()
                    .isBlank()) {
                continue;
            }
            MidiInPort dawIn = portsManager.getInput(outputDevice.getDawMidiDevice())
                    .orElse(null);
            MidiOutPort midiOut = portsManager.getOutput(outputDevice.getOutputMidiDevice())
                    .orElse(null);
            if (dawIn == null || midiOut == null) {
                continue;
            }
            String key = outputDevice.getDeviceName();
            desired.put(key, new DawBinding(outputDevice, dawIn, midiOut,
                    (device, event) -> onDAWEvent(outputDevice, midiOut, event)));
        }

        // Remove bindings whose port instance was replaced or whose device is no longer available.
        for (String key : List.copyOf(dawBindings.keySet())) {
            DawBinding existing = dawBindings.get(key);
            DawBinding replacement = desired.get(key);
            if (replacement == null || existing.input() != replacement.input() || existing.output() != replacement.output()) {
                removeDawBinding(key, existing);
                inputTransformers.remove(key);
            }
        }

        for (Map.Entry<String, DawBinding> entry : desired.entrySet()) {
            String key = entry.getKey();
            DawBinding binding = entry.getValue();
            if (dawBindings.containsKey(key)) {
                continue;
            }
            try {
                MidiTransformer transformer = createTransformer(dawDevice, binding.outputDevice());
                binding.input()
                        .open();
                binding.input()
                        .addListener(binding.listener());
                dawBindings.put(key, binding);
                inputTransformers.put(key, transformer);
                log.info("DAW input MIDI port '{}' will go to device '{}' on output MIDI port '{}'",
                        binding.outputDevice()
                                .getDawMidiDevice(),
                        binding.outputDevice()
                                .getDeviceName(),
                        binding.outputDevice()
                                .getOutputMidiDevice());
            } catch (RuntimeException e) {
                log.error("Unable to open DAW input MIDI port '{}' for device '{}'",
                        binding.outputDevice()
                                .getDawMidiDevice(),
                        binding.outputDevice()
                                .getDeviceName(), e);
                try {
                    binding.input()
                            .removeListener(binding.listener());
                    binding.input()
                            .close();
                } catch (RuntimeException closeError) {
                    log.warn("Unable to close DAW input MIDI port '{}'", binding.input()
                            .getName(), closeError);
                }
            }
        }
        log.info("------------------------------------------------------------------------");
    }

    private void removeDawBinding(String key, DawBinding binding) {
        dawBindings.remove(key);
        binding.input()
                .removeListener(binding.listener());
        try {
            binding.input()
                    .close();
        } catch (RuntimeException e) {
            log.warn("Unable to close DAW input MIDI port '{}'", binding.input()
                    .getName(), e);
        }
    }

    /**
     * Rebind the router to the current MIDI port instances after a port scan. Only routes whose
     * ports were added, removed or replaced are touched.
     */
    public void refreshPorts() {
        log.info("------------------------------------------------------------------------");
        log.info("Refresh MIDI router ports...");
        var cfg = configurationService.getProjectConfiguration();
        changeMasterInputs(Optional.ofNullable(cfg.getSelectedInputs())
                .orElse(List.of()));
        if (mainDestination != null) {
            try {
                changeMainDestination(mainDestination);
            } catch (RuntimeException e) {
                log.error("Unable to rebind the main MIDI destination '{}'", mainDestination.getDeviceName(), e);
            }
        }
        inputsPassThrough.reconcilePorts();
        inputsPassThrough.reapplyCallbacks();
        devicePassThrough.reconcilePorts();
        listenDawOutputs();
        log.info("MIDI router ports refreshed.");
    }

    public void addControllerValueListener(Consumer<MidiControllerValueEvent> listener) {
        if (listener != null) {
            controllerValueListeners.add(listener);
        }
    }

    public void removeControllerValueListener(Consumer<MidiControllerValueEvent> listener) {
        if (listener != null) {
            controllerValueListeners.remove(listener);
        }
    }

    public void addActivityListener(Consumer<MidiActivityEvent> listener) {
        if (listener != null) {
            activityListeners.add(listener);
        }
    }

    public void removeActivityListener(Consumer<MidiActivityEvent> listener) {
        if (listener != null) {
            activityListeners.remove(listener);
        }
    }

    private void notifyActivity(MidiActivityDirection direction, String name) {
        MidiActivityEvent event = new MidiActivityEvent(direction, name);
        for (Consumer<MidiActivityEvent> listener : activityListeners) {
            try {
                listener.accept(event);
            } catch (RuntimeException e) {
                log.warn("Unable to notify MIDI activity", e);
            }
        }
    }

    public static boolean isPerformanceMessage(CustomMidiEvent event) {
        int status = event.getMessage()
                .getStatus() & 0xFF;
        return (status >= 0x80 && status < 0xF0) || status == 0xFE;
    }

    private void onControllerValue(MidiControllerValueEvent event) {
        for (Consumer<MidiControllerValueEvent> listener : controllerValueListeners) {
            try {
                listener.accept(event);
            } catch (RuntimeException e) {
                log.warn("Unable to notify modulation matrix controller value", e);
            }
        }
    }

    public RoutingSource getRoutingSourceByName(String deviceOrPortName) {
        var cfg = configurationService.getProjectConfiguration();
        Optional<MidiDeviceDefinition> optionalDevice = cfg.getMidiDeviceLibrary()
                .getDevice(deviceOrPortName);
        var device = optionalDevice.orElse(null);
        var portName = optionalDevice
                .map(MidiDeviceDefinition::getInputMidiDevice)
                .orElse(deviceOrPortName);
        var port = cfg.getMidiPortsManager()
                .getInput(portName)
                .orElseThrow(() ->
                        optionalDevice.map(d -> new MidiError("The port '" + portName +
                                        "' declared in the device '" + d.getDeviceName() + "' does not exist in the system"))
                                .orElse(new MidiError("The port " + portName +
                                        " does not exist in the system")));
        return new RoutingSource(device, port);
    }

    private Optional<RoutingSource> resolveRoutingSource(String deviceOrPortName) {
        var cfg = configurationService.getProjectConfiguration();
        Optional<MidiDeviceDefinition> optionalDevice = cfg.getMidiDeviceLibrary()
                .getDevice(deviceOrPortName);
        var device = optionalDevice.orElse(null);
        var portName = optionalDevice
                .map(MidiDeviceDefinition::getInputMidiDevice)
                .orElse(deviceOrPortName);
        if (portName == null || portName.isBlank()) {
            return Optional.empty();
        }
        var port = cfg.getMidiPortsManager()
                .getInput(portName)
                .orElse(null);
        if (port == null) {
            return Optional.empty();
        }
        RoutingSource existing = sources.get(port.getName());
        if (existing != null && existing.usesPort(port) && existing.getDevice() == device) {
            return Optional.of(existing);
        }
        return Optional.of(new RoutingSource(device, port));
    }

    /**
     * The GUI controller calls this method to change the master inputs (MIDI controller devices).
     * <p>Ports that are currently unavailable are kept in the desired list and retried on the next
     * port refresh, instead of preventing the other inputs from opening.</p>
     */
    public void changeMasterInputs(List<String> masterInputsNames) {
        desiredMasterInputs = masterInputsNames == null ? List.of() : List.copyOf(masterInputsNames);
        reconcileMasterInputs();
    }

    private void reconcileMasterInputs() {
        Map<String, RoutingSource> resolved = new LinkedHashMap<>();
        for (String name : desiredMasterInputs) {
            resolveRoutingSource(name).ifPresentOrElse(source -> resolved.put(source.getPortName(), source),
                    () -> log.warn("MIDI master input '{}' is not available yet, it will be retried on the next port scan", name));
        }

        // Close the sources that were removed or whose port instance changed.
        for (String key : List.copyOf(sources.keySet())) {
            RoutingSource current = sources.get(key);
            RoutingSource replacement = resolved.get(key);
            if (replacement != current) {
                current.removeListener(mainSourceEventListener);
                try {
                    current.close();
                } catch (IOException e) {
                    log.warn("Unable to close routing source '{}'", key, e);
                }
            }
        }

        // Open the sources that are not already active.
        for (Map.Entry<String, RoutingSource> entry : List.copyOf(resolved.entrySet())) {
            RoutingSource source = entry.getValue();
            RoutingSource current = sources.get(entry.getKey());
            if (current == source) {
                continue;
            }
            try {
                source.open();
            } catch (MidiError e) {
                log.error("Unable to open routing source for {}", source.getDeviceName(), e);
                resolved.remove(entry.getKey());
            }
        }

        sources.keySet()
                .removeIf(key -> resolved.get(key) != sources.get(key));
        resolved.forEach((key, source) -> {
            if (sources.get(key) != source) {
                sources.put(key, source);
            }
        });

        installMainSourceListenerWithTransformer(mainDestination);
        inputsPassThrough.reapplyCallbacks();
    }

    /**
     * The GUI controller call this method to change the main MIDI destination
     * <p>Not only we open the MIDI out of this device, but also the MIDI in</p>
     */
    public void changeMainDestination(MidiDeviceDefinition device) {
        var cfg = configurationService.getProjectConfiguration();

        closeMainDestinationListener();
        closeMainOutput();
        mainDestination = device;
        mainDestinationMidiOut = null;
        mainDestinationMidiIn = null;
        if (device != null) {
            mainDestinationMidiOut = cfg.getMidiPortsManager()
                    .getOutput(device.getOutputMidiDevice())
                    .orElse(null);
            mainDestinationMidiIn = cfg.getMidiPortsManager()
                    .getInput(device.getInputMidiDevice())
                    .orElse(null);
            if (mainDestinationMidiOut != null) {
                mainDestinationMidiOut.open();
                installMainSourceListenerWithTransformer(mainDestination);
                log.info("Main destination: device '{}' on output MIDI port '{}'", device.getDeviceName(), mainDestinationMidiOut.getName());
            } else {
                log.warn("Device '{}' has no output MIDI port (configured port: '{}')", device.getDeviceName(), device.getOutputMidiDevice());
            }
            if (mainDestinationMidiIn != null) {
                mainDestinationMidiIn.open();
                addMainDestinationListener(device);
                log.info("Main destination: device '{}' on input MIDI port '{}'", device.getDeviceName(), mainDestinationMidiIn.getName());
            } else {
                log.warn("Device '{}' has no input MIDI port (configured port: '{}')", device.getDeviceName(), device.getInputMidiDevice());
            }
        }
    }

    /**
     * The GUI call this method to select secondary MIDI destinations
     *
     * @param deviceOrPortNames {@link MidiDeviceDefinition} names or {@link MidiOutPort} names
     */
    public void changeSecondaryOutputs(List<String> deviceOrPortNames) {
        inputsPassThrough.changePorts(deviceOrPortNames);
    }

    public void changeDevicePassThrough(List<String> deviceOrPortNames) {
        devicePassThrough.changePorts(deviceOrPortNames);
    }

    /**
     * This listener receive messages from the master keyboard controller and redirect the traffic to the currently selected synth
     * <p>A specific {@link MidiTransformer} will take care of CC/NRPN conversion</p>
     */
    public void onMainSourceEvent(MidiInPort midiInPort, CustomMidiEvent event) {
        String deviceName = midiInPort.getName();
        RoutingSource source = sources.get(deviceName);
        if (event.getMessage()
                .getStatus() <= 0xF0) {
            if (source != null && source.withDevice()) {
                log.info("onMainSourceEvent: Receive from device '{}' on MIDI port '{}': {}", source.getDeviceName(), deviceName, event);
            } else {
                log.info("onMainSourceEvent: Receive from MIDI port '{}': {}", deviceName, event);
            }
        }

        // note that transformed can be empty, especially when NPRN are received in multiple Midi events
        CustomMidiEvent inputEventWithOutputChannel = enforceMidiChannel(event, outputChannel);
        List<CustomMidiEvent> transformed = Optional.ofNullable(inputTransformers.get(deviceName))
                .map(t -> t.transform(outputChannel, inputEventWithOutputChannel))
                .orElse(List.of(inputEventWithOutputChannel));
        if (mainDestinationMidiOut != null && !mainDestinationMidiOutMuted) {
            if (mainDestination != null && isPerformanceMessage(event)) {
                notifyActivity(MidiActivityDirection.OUT, mainDestination.getDeviceName());
            }
            redirectTrafficToMainOutput(source, event, transformed);
        } else if (event.getMessage()
                .getStatus() <= 0xF0) {
            log.info("No main destination output (device: '{}'), event not routed",
                    mainDestination == null ? "<none>" : mainDestination.getDeviceName());
        }
        redirectTrafficToSecondaryOutputs(source, event);
    }

    public void changeOutputChannel(Integer channel) {
        log.info("New output channel in MIDI router: {}", channel);
        outputChannel = channel;
    }

    /**
     * Rebuild the active transformers with the modulation matrix stored in the project configuration.
     * <p>The maps are replaced atomically, so the MIDI listener threads immediately use the new
     * mappings without reopening ports or reinstalling listeners.</p>
     */
    public void refreshModulationMatrices() {
        log.info("Refresh modulation matrices...");
        List<ModulationMatrix> matrices = currentModulationMatrices();
        inputTransformers.replaceAll((key, transformer) -> new MidiTransformer(
                transformer.getInputDevice(),
                transformer.getOutputDevice(),
                controllerMessageListener,
                ModulationMatrixResolver.resolve(transformer.getInputDevice(), transformer.getOutputDevice(), matrices),
                this::onControllerValue));
        sources.values()
                .forEach(source -> source.refreshSecondaryTransformers(controllerMessageListener, matrices));
        // A raw input port selected in Inputs has no device at routing installation time. Once a
        // preview or a saved user device defines it, install its transformer without reopening ports.
        if (mainDestination != null) {
            var library = configurationService.getProjectConfiguration()
                    .getMidiDeviceLibrary();
            for (RoutingSource source : sources.values()) {
                String key = source.getPortName();
                MidiTransformer existing = inputTransformers.get(key);
                MidiDeviceDefinition inputDevice = existing != null
                        ? existing.getInputDevice()
                        : source.getDevice();
                if (inputDevice == null) {
                    inputDevice = findDeviceForInputPort(library, key);
                }
                if (inputDevice != null && (existing == null || existing.getInputDevice() != inputDevice)) {
                    inputTransformers.put(key, createTransformer(inputDevice, mainDestination));
                }
            }
        }
        log.info("Modulation matrices refreshed.");
    }

    private MidiDeviceDefinition findDeviceForInputPort(MidiDeviceLibrary library, String portName) {
        if (library == null || library.getDevices() == null || portName == null) {
            return null;
        }
        return library.getDevices()
                .values()
                .stream()
                .filter(device -> portName.equals(device.getInputMidiDevice()))
                .findFirst()
                .orElse(null);
    }

    private MidiTransformer createTransformer(MidiDeviceDefinition inputDevice, MidiDeviceDefinition outputDevice) {
        return new MidiTransformer(
                inputDevice,
                outputDevice,
                controllerMessageListener,
                ModulationMatrixResolver.resolve(inputDevice, outputDevice, currentModulationMatrices()),
                this::onControllerValue);
    }

    private List<ModulationMatrix> currentModulationMatrices() {
        return Optional.ofNullable(configurationService.getProjectConfiguration()
                        .getModulationMatrices())
                .orElse(List.of());
    }

    public void terminate() {
        log.info("Shutdown Midi Router...");
        liveOutputSender.releaseAll();
        try {
            if (mainDestinationMidiOut != null) {
                log.info("Close Main output: '{}'", mainDestinationMidiOut.getName());
                mainDestinationMidiOut.close();
            }
            inputsPassThrough.closePorts();
            devicePassThrough.closePorts();
            for (RoutingSource source : sources.values()) {
                log.info("Close Routine Source input: '{}'", source.getPortName());
                source.close();
            }
            closeMainDestinationListener();
            for (String key : List.copyOf(dawBindings.keySet())) {
                DawBinding binding = dawBindings.get(key);
                log.info("Close DAW input '{}'", binding.input()
                        .getName());
                removeDawBinding(key, binding);
            }

        } catch (IOException e) {
            throw new ApplicationError(e);
        }
        log.info("Midi Router terminated.");
    }

    public void mute(String device, boolean mute) {
        if (mainDestination != null && mainDestination.getDeviceName()
                .equals(device)) {
            mainDestinationMidiOutMuted = mute;
        }
        inputsPassThrough.mute(device, mute);
        devicePassThrough.mute(device, mute);
    }

    public void sendToMainDestination(CustomMidiEvent outputEvent) {
        sendToMainDestination(List.of(outputEvent));
    }

    private void sendToMainDestination(List<CustomMidiEvent> outputEvents) {
        if (mainDestinationMidiOut != null && !mainDestinationMidiOutMuted) {
            liveOutputSender.send(mainDestination, mainDestinationMidiOut, outputEvents);
        }
    }

    /**
     * Send a controller value directly to the main destination, without going through a source
     * mapping. Used by the modulation matrix dialog when the user edits or drags a target value.
     */
    public void sendControllerValueToMainDestination(MidiDeviceController controller, int value) {
        if (controller == null) {
            return;
        }
        MidiControllerValue midiValue = MidiControllerValue.from32BitsSignedValue(value);
        int controllerId = controller.getId();
        ControllerValueType type = controller.getType();
        List<CustomMidiEvent> events = switch (type) {
            case CC -> MidiControllerFactory.forge7BitsCC(outputChannel, controllerId, midiValue);
            case CC_MSB_LSB -> MidiControllerFactory.forge14BitsCC(outputChannel, controllerId, midiValue);
            case NRPN_MSB -> MidiControllerFactory.forge7bitsNRPN(outputChannel, false, controllerId, midiValue, type);
            case NRPN_LSB -> MidiControllerFactory.forge7bitsNRPN(outputChannel, false, controllerId, midiValue, type);
            case NRPN_MSB_LSB -> MidiControllerFactory.forge14bitsNRPN(outputChannel, false, controllerId, midiValue);
            case RPN_MSB -> MidiControllerFactory.forge7bitsRPN(outputChannel, false, controllerId, midiValue, type);
            case RPN_LSB -> MidiControllerFactory.forge7bitsRPN(outputChannel, false, controllerId, midiValue, type);
            case RPN_MSB_LSB -> MidiControllerFactory.forge14bitsRPN(outputChannel, false, controllerId, midiValue);
            case SYSEX -> MidiControllerFactory.forgeSYSEX(outputChannel, false, controller, midiValue);
        };
        if (mainDestinationMidiOut == null || mainDestinationMidiOutMuted) {
            log.warn("Cannot send controller '{}' = {}: no active main destination output (device: '{}')",
                    controller.getName(), value,
                    mainDestination == null ? "<none>" : mainDestination.getDeviceName());
        } else {
            for (CustomMidiEvent event : events) {
                log.info("Send controller '{}' = {} to device '{}' on MIDI port '{}': {}",
                        controller.getName(), value,
                        mainDestination == null ? "<none>" : mainDestination.getDeviceName(),
                        mainDestinationMidiOut.getName(), event.getHexValuesSpaced());
            }
            sendToMainDestination(events);
        }
        onControllerValue(new MidiControllerValueEvent(
                null,
                null,
                0,
                mainDestination == null ? null : mainDestination.getDeviceName(),
                controller,
                value));
    }

    private void onInputsPassThroughClosed(MidiDeviceDefinition midiDeviceDefinition) {
        sources.values()
                .forEach(src -> src.removeSecondaryTransformer(midiDeviceDefinition.getOutputMidiDevice()));
    }

    private void closeMainOutput() {
        if (mainDestinationMidiOut != null) {
            liveOutputSender.release(mainDestinationMidiOut.getName());
            mainDestinationMidiOut.close();
            mainDestinationMidiOut = null;
        }
    }

    private void onInputsPassthroughOpen(MidiOutPort midiOutPort) {
        // install transformers
        var cfg = configurationService.getProjectConfiguration();
        cfg.getMidiDeviceLibrary()
                .getDevice(MidiDeviceDefinition.DAW_DEVICE_NAME)
                .ifPresent(dawDevice -> sources.values()
                        .forEach(src -> src.addSecondaryOutputTransformer(midiOutPort, dawDevice, controllerMessageListener,
                                Optional.ofNullable(cfg.getModulationMatrices())
                                        .orElse(List.of()))));
    }

    /**
     * This listener receive message from the currently selected synth.
     * <p>We notify the GUI about what we receive and forward to selected ports</p>
     */
    private void onMainDestinationEvent(MidiInPort midiInPort, CustomMidiEvent event) {
        if (event.getMessage()
                .getStatus() != ShortMessage.ACTIVE_SENSING && event.getMessage()
                .getStatus() != ShortMessage.TIMING_CLOCK) {
            log.info("onMainDestinationEvent: Receive from device '{}' on MIDI port '{}': {}",
                    mainDestination == null ? "<none>" : mainDestination.getDeviceName(), midiInPort.getName(), event.toString());
        }
        devicePassThrough.send(event);
    }

    /**
     * Send events to the secondary outputs (typically the DAW)
     * <p>If one of them is the same as the input, we send the origin event instead of the transformed ones</p>
     */
    private void redirectTrafficToSecondaryOutputs(RoutingSource source, CustomMidiEvent event) {
        inputsPassThrough.forEach(midiOut -> {
            String sourceDescription = source.withDevice()
                    ? "device '%s' on MIDI port '%s'".formatted(source.getDeviceName(), source.getPortName())
                    : "MIDI port '%s'".formatted(source.getPortName());
            String targetPort = midiOut.getName();
            if (targetPort
                    .equals(source.getPortName())) {
                log.info("\tSecondaryOutput routed 'As Is' from {} to MIDI port '{}': {}", sourceDescription, targetPort, event.toString());
                midiOut.send(event);
            } else if (!source.withDevice()) {
                CustomMidiEvent forwarded = enforceMidiChannel(event, outputChannel);
                log.info("\tSecondaryOutput routed 'As Is' from {} to MIDI port '{}': {}", sourceDescription, targetPort, forwarded.toString());
                midiOut.send(forwarded);
            } else {
                List<CustomMidiEvent> transformed = source.transformToSecondaryOutput(midiOut, outputChannel, event);
                for (var evt : transformed) {
                    log.info("\tSecondaryOutput routed 'Transformed' from {} to MIDI port '{}': {}", sourceDescription, targetPort, evt.toString());
                    midiOut.send(evt);
                }
            }
        });
    }

    /**
     * Send events to the main output (the currently selected synth)
     * <p>If output is the same as the input, we send the origin event instead of the transformed ones</p>
     */
    private void redirectTrafficToMainOutput(RoutingSource source, CustomMidiEvent event, List<CustomMidiEvent> transformed) {
        String destination = "device '%s' on MIDI port '%s'".formatted(
                mainDestination == null ? "<none>" : mainDestination.getDeviceName(),
                mainDestinationMidiOut.getName());
        if (mainDestinationMidiOut.getName()
                .equals(source.getPortName())) {
            log.info("\tMainOutput routed 'As Is' to {}: {}", destination, event.toString());
            sendToMainDestination(event);
        } else {
            for (CustomMidiEvent outputEvent : transformed) {
                if (outputEvent.getMessage()
                        .getStatus() <= 0xF0) {
                    log.info("\tMainOutput routed 'Transformed' to {}: {}", destination, outputEvent);
                }
            }
            sendToMainDestination(transformed);
        }
    }

    /**
     * This listener redirect traffic from DAW ({@link #secondaryInputs}) to the right synth
     * <p>A specific {@link MidiTransformer} will take care of CC/NRPN conversion</p>
     */
    private void onDAWEvent(MidiDeviceDefinition outputDevice, MidiOutPort midiOutPort, CustomMidiEvent event) {
        if (event.getMessage()
                .getStatus() <= 0xF0) {
            log.info("Receive from DAW, targeting device '{}' on MIDI port '{}': {}",
                    outputDevice.getDeviceName(), midiOutPort.getName(), event);
        }
        // The output may be a local port or a remote one. Open it on first use so a device driven
        // only by the DAW works, even when it is not the main destination.
        try {
            if (!midiOutPort.isOpen()) {
                midiOutPort.open();
            }
        } catch (RuntimeException e) {
            log.error("Unable to open DAW destination '{}' for device '{}'", midiOutPort.getName(), outputDevice.getDeviceName(), e);
            return;
        }

        MidiTransformer transformer = inputTransformers.get(outputDevice.getDeviceName());
        if (transformer == null) {
            log.warn("No DAW transformer installed for device '{}', event ignored", outputDevice.getDeviceName());
            return;
        }
        List<CustomMidiEvent> transformed = transformer.transform(-1, event);
        for (CustomMidiEvent outputEvent : transformed) {
            if (outputEvent.getMessage()
                    .getStatus() <= 0xF0) {
                log.info("   Route to device '{}' on MIDI port '{}': {}",
                        outputDevice.getDeviceName(), midiOutPort.getName(), outputEvent);
            }
        }
        liveOutputSender.send(outputDevice, midiOutPort, transformed);
    }

    /**
     * Stop listening the master keyboard controller
     */
    private void closeMainSourceListener() {
        sources.forEach((inputPortName, src) ->
        {
            log.info("Stop listening {}", src.getPortName());
            src.removeListener(mainSourceEventListener);
        });
    }

    /**
     * Stop listening the selected synth
     */
    private void closeMainDestinationListener() {
        if (mainDestinationMidiIn != null) {
            log.info("Stop Main input '{}'", mainDestinationMidiIn.getName());
            mainDestinationMidiIn.removeListener(mainDestinationEventListener);
            mainDestinationMidiIn.close();
            mainDestinationMidiIn = null;
        }
    }

    /**
     * Start listening the selected synth
     */
    private void addMainDestinationListener(MidiDeviceDefinition device) {
        if (mainDestinationMidiIn != null) {
            try {
                mainDestinationMidiIn.addListener(mainDestinationEventListener);
            } catch (MidiError e) {
                throw new ApplicationError(e);
            }
        }
    }

    /**
     * Start listening the master keyboard controller
     * <p>{@link #controllerMessageListener} will be notified when a CC or NRPN is detected</p>
     */
    private void installMainSourceListenerWithTransformer(MidiDeviceDefinition output) {
        sources.values()
                .forEach(src -> {
                    try {
                        if (src.withDevice()) {
                            log.info("Start listening device '{}' on input MIDI port '{}'", src.getDeviceName(), src.getPortName());
                        } else {
                            log.info("Start listening on input MIDI port '{}'", src.getPortName());
                        }
                        src.addListener(mainSourceEventListener);
                        if (src.withDevice()) {
                            inputTransformers.put(src.
                                    getPortName(), createTransformer(src.getDevice(), output));
                        } else {
                            var library = configurationService.getProjectConfiguration()
                                    .getMidiDeviceLibrary();
                            MidiDeviceDefinition rawDevice = findDeviceForInputPort(library, src.getPortName());
                            if (rawDevice != null) {
                                inputTransformers.put(src.getPortName(), createTransformer(rawDevice, output));
                            }
                        }
                    } catch (MidiError e) {
                        throw new ApplicationError(e);
                    }
                });
    }

    private void dumpListeners(String name, MidiInPort device) {
        log.info("#### LISTENERS for {} on {}:", name, device.getName());
        device.getListeners()
                .forEach(l -> log.info("#### LISTENER {}", l.getClass()
                        .getName()));
    }


}
