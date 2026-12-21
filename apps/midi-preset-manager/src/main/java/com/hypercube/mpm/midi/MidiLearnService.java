package com.hypercube.mpm.midi;

import com.hypercube.mpm.config.ConfigurationService;
import com.hypercube.mpm.config.ProjectConfiguration;
import com.hypercube.workshop.midiworkshop.api.CustomMidiEvent;
import com.hypercube.workshop.midiworkshop.api.MidiControlNames;
import com.hypercube.workshop.midiworkshop.api.ports.local.in.MidiInPort;
import com.hypercube.workshop.midiworkshop.api.ports.remote.client.NetworkMidiOutPort;
import com.hypercube.workshop.midiworkshop.api.sysex.library.MidiDeviceLibrary;
import com.hypercube.workshop.midiworkshop.api.sysex.library.device.ControllerKey;
import com.hypercube.workshop.midiworkshop.api.sysex.library.device.ControllerValueType;
import com.hypercube.workshop.midiworkshop.api.sysex.library.device.MidiDeviceController;
import com.hypercube.workshop.midiworkshop.api.sysex.library.device.MidiDeviceDefinition;
import jakarta.annotation.PreDestroy;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.sound.midi.MidiMessage;
import javax.sound.midi.ShortMessage;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

/**
 * Listen to MIDI input ports while the modulation matrix dialog is in MIDI learn mode.
 * <p>Sources are the devices selected in the main window Inputs section (including raw input
 * ports), or the virtual DAW device when the DAW matrix is edited. The target is always the device
 * selected in the main window. Every opened port is ref-counted by {@link MidiInPort}: the service
 * opens it while learning and closes that one reference on stop, so ports shared with the MIDI
 * router stay alive.</p>
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class MidiLearnService {
    /**
     * Time to wait for the complementary CC of a standard 14-bit pair before emitting a lone
     * 7-bit CC. Most hardware sends both messages back to back within a few milliseconds.
     */
    private static final long UNKNOWN_CC_PAIR_DELAY_MS = 80;
    private final ConfigurationService configurationService;
    private final ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor(runnable -> {
        Thread thread = new Thread(runnable, "mpm-midi-learn-cc-pair");
        thread.setDaemon(true);
        return thread;
    });

    @PreDestroy
    public void shutdown() {
        scheduler.shutdownNow();
    }

    public enum Role {
        SOURCE,
        TARGET
    }

    /**
     * A controller event detected during MIDI learn. {@code rawPort} is true when the event comes
     * from an input port not mapped to any library device yet; {@code deviceName} is then a
     * proposed name for the user device that will be created on save.
     */
    public record LearnedController(Role role, String deviceName, String portName, boolean rawPort,
                                    MidiDeviceController controller, int value) {
    }

    @Getter
    private volatile boolean running;
    private final List<PortBinding> bindings = new ArrayList<>();
    private Consumer<LearnedController> consumer;

    /**
     * Start listening for the Inputs modulation matrix (selected Inputs -> selected device).
     * Returns human-readable warnings for ports that could not be listened to.
     */
    public synchronized List<String> start(Consumer<LearnedController> eventConsumer) {
        return start(eventConsumer, ModulationMatrixKind.INPUTS);
    }

    /**
     * Start listening for the given modulation matrix kind. Returns human-readable warnings for
     * ports that could not be listened to.
     */
    public synchronized List<String> start(Consumer<LearnedController> eventConsumer, ModulationMatrixKind kind) {
        stop();
        this.consumer = eventConsumer;
        ModulationMatrixKind matrixKind = kind == null ? ModulationMatrixKind.INPUTS : kind;
        ProjectConfiguration cfg = configurationService.getProjectConfiguration();
        MidiDeviceLibrary library = cfg.getMidiDeviceLibrary();
        List<String> warnings = new ArrayList<>();
        if (cfg.getMidiPortsManager() == null || library == null) {
            warnings.add("MIDI ports or device library unavailable");
            return warnings;
        }

        Map<String, List<Context>> contextsByPort = new LinkedHashMap<>();
        Set<String> dedup = new LinkedHashSet<>();
        Set<String> dawPorts = new LinkedHashSet<>();
        if (library.getDevices() != null) {
            library.getDevices()
                    .values()
                    .stream()
                    .map(MidiDeviceDefinition::getDawMidiDevice)
                    .filter(port -> port != null && !port.isBlank())
                    .forEach(dawPorts::add);
        }
        MidiDeviceDefinition dawDevice = library.getDevice(MidiDeviceDefinition.DAW_DEVICE_NAME)
                .orElse(null);
        if (dawDevice == null && matrixKind == ModulationMatrixKind.DAW) {
            log.warn("MIDI learn: DAW device is not defined in the library");
        }
        MidiDeviceDefinition targetDevice = selectedTargetDevice(cfg, library);

        if (matrixKind == ModulationMatrixKind.DAW) {
            if (dawDevice != null && targetDevice != null) {
                String dawPort = targetDevice.getDawMidiDevice();
                if (dawPort != null && !dawPort.isBlank() && !isRemotePort(dawPort)) {
                    addContext(contextsByPort, dedup, dawPort,
                            new Context(Role.SOURCE, dawDevice.getDeviceName(), dawPort, false, dawDevice));
                }
            }
        } else {
            // Only the devices selected in the main window Inputs are listened to as sources.
            List<MidiInputs.Entry> inputEntries = MidiInputs.build(cfg);
            Set<String> reservedNames = new LinkedHashSet<>();
            if (library.getDevices() != null) {
                reservedNames.addAll(library.getDevices()
                        .keySet());
            }
            for (String selectedInput : Optional.ofNullable(cfg.getSelectedInputs())
                    .orElse(List.of())) {
                MidiInputs.Entry entry = findInputEntry(inputEntries, selectedInput);
                if (entry == null || isRemotePort(entry.portName())) {
                    continue;
                }
                if (entry.device() != null) {
                    addContext(contextsByPort, dedup, entry.portName(),
                            new Context(Role.SOURCE, entry.device()
                                    .getDeviceName(), entry.portName(), false, entry.device()));
                } else if (dawDevice == null || !dawPorts.contains(entry.portName())) {
                    String proposed = MidiInputs.proposeDeviceName(library, entry.portName(), reservedNames);
                    reservedNames.add(proposed);
                    addContext(contextsByPort, dedup, entry.portName(),
                            new Context(Role.SOURCE, proposed, entry.portName(), true, null));
                }
            }
        }

        // The target is only the device selected in the main window (synth MIDI OUT -> PC IN).
        if (targetDevice != null) {
            String inputPort = targetDevice.getInputMidiDevice();
            if (inputPort != null && !inputPort.isBlank() && !isRemotePort(inputPort)) {
                addContext(contextsByPort, dedup, inputPort,
                        new Context(Role.TARGET, targetDevice.getDeviceName(), inputPort, false, targetDevice));
            }
        }

        List<PortCandidate> candidates = new ArrayList<>();
        for (Map.Entry<String, List<Context>> entry : contextsByPort.entrySet()) {
            String portName = entry.getKey();
            if (isRemotePort(portName)) {
                continue;
            }
            Optional<MidiInPort> port;
            try {
                port = cfg.getMidiPortsManager()
                        .getInput(portName);
            } catch (RuntimeException e) {
                log.warn("MIDI learn: unable to resolve input port '{}'", portName, e);
                warnings.add("Unable to resolve port: " + portName);
                continue;
            }
            if (port.isEmpty()) {
                warnings.add("Port not found: " + portName);
                log.warn("MIDI learn: input port '{}' does not exist in the system", portName);
                continue;
            }
            candidates.add(new PortCandidate(portName, port.get(), entry.getValue()));
        }

        // Ports are independent: open them concurrently so a slow driver does not delay the others.
        List<OpenAttempt> attempts = new ArrayList<>();
        try (ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor()) {
            List<Future<OpenAttempt>> futures = candidates.stream()
                    .map(candidate -> executor.submit(() -> openPort(candidate)))
                    .toList();
            for (int i = 0; i < futures.size(); i++) {
                PortCandidate candidate = candidates.get(i);
                try {
                    attempts.add(futures.get(i)
                            .get());
                } catch (InterruptedException e) {
                    Thread.currentThread()
                            .interrupt();
                    log.warn("MIDI learn: opening '{}' was interrupted", candidate.portName(), e);
                    attempts.add(OpenAttempt.failure(candidate.portName(), candidate.contexts(),
                            "MIDI learn failed: interrupted"));
                } catch (ExecutionException e) {
                    Throwable cause = e.getCause();
                    log.warn("MIDI learn: unexpected error while opening '{}'", candidate.portName(), cause);
                    attempts.add(OpenAttempt.failure(candidate.portName(), candidate.contexts(),
                            "MIDI learn failed: " + Optional.ofNullable(cause.getMessage())
                                    .orElse(cause.getClass()
                                            .getSimpleName())));
                }
            }
        }
        for (OpenAttempt attempt : attempts) {
            if (attempt.binding() != null) {
                bindings.add(attempt.binding());
                log.info("MIDI learn: listening on '{}' ({})", attempt.portName(), attempt.contexts()
                        .stream()
                        .map(context -> context.role() + ":" + context.deviceName())
                        .toList());
            } else if (attempt.warning() != null) {
                warnings.add(attempt.warning());
            }
        }

        running = !bindings.isEmpty();
        if (bindings.isEmpty()) {
            this.consumer = null;
            log.warn("MIDI learn: no MIDI input port available");
            warnings.add("No MIDI input port available for MIDI learn");
        }
        return warnings;
    }

    private static boolean isRemotePort(String portName) {
        return NetworkMidiOutPort.isRemoteAddress(portName) || NetworkMidiOutPort.isRemoteHostPort(portName);
    }

    private static MidiDeviceDefinition selectedTargetDevice(ProjectConfiguration cfg, MidiDeviceLibrary library) {
        String selectedOutput = cfg.getSelectedOutput();
        if (selectedOutput == null || selectedOutput.isBlank()) {
            return null;
        }
        return MidiInputs.resolveDevice(library, selectedOutput);
    }

    private static MidiInputs.Entry findInputEntry(List<MidiInputs.Entry> entries, String selectedInput) {
        if (selectedInput == null || selectedInput.isBlank()) {
            return null;
        }
        return entries.stream()
                .filter(entry -> selectedInput.equals(entry.label())
                        || selectedInput.equals(entry.portName())
                        || entry.device() != null && selectedInput.equals(entry.device()
                                .getDeviceName()))
                .findFirst()
                .orElse(null);
    }

    private OpenAttempt openPort(PortCandidate candidate) {
        MidiInPort port = candidate.port();
        PortBinding binding = new PortBinding(port, candidate.contexts(), this);
        try {
            port.open();
            port.addListener(binding.listener);
            return new OpenAttempt(candidate.portName(), candidate.contexts(), binding, null);
        } catch (RuntimeException e) {
            log.warn("MIDI learn: unable to open input port '{}'", candidate.portName(), e);
            try {
                port.close();
            } catch (RuntimeException ignored) {
                // Nothing else to do, the port never started listening.
            }
            return OpenAttempt.failure(candidate.portName(), candidate.contexts(),
                    "Unable to open port: " + candidate.portName());
        }
    }

    public synchronized void stop() {
        if (bindings.isEmpty()) {
            running = false;
            consumer = null;
            return;
        }
        List<PortBinding> toClose = new ArrayList<>(bindings);
        bindings.clear();
        running = false;
        consumer = null;
        for (PortBinding binding : toClose) {
            binding.deactivate();
            try {
                binding.port.removeListener(binding.listener);
            } catch (RuntimeException e) {
                log.warn("MIDI learn: unable to remove listener from '{}'", binding.port.getName(), e);
            }
        }
        // Closing a Java Sound input thread can block, so release every port concurrently.
        try (ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor()) {
            var futures = toClose.stream()
                    .map(binding -> executor.submit(() -> {
                        try {
                            binding.port.close();
                        } catch (RuntimeException e) {
                            log.warn("MIDI learn: unable to close '{}'", binding.port.getName(), e);
                        }
                    }))
                    .toList();
            for (Future<?> future : futures) {
                try {
                    future.get();
                } catch (InterruptedException e) {
                    Thread.currentThread()
                            .interrupt();
                    log.warn("MIDI learn: closing ports was interrupted");
                } catch (ExecutionException e) {
                    log.warn("MIDI learn: unable to close port", e.getCause());
                }
            }
        }
    }

    private void addContext(Map<String, List<Context>> contextsByPort, Set<String> dedup,
                            String portName, Context context) {
        String key = context.role() + "\u0000" + context.deviceName() + "\u0000" + portName;
        if (dedup.add(key)) {
            contextsByPort.computeIfAbsent(portName, name -> new ArrayList<>())
                    .add(context);
        }
    }

    private void emit(LearnedController learnedController) {
        Consumer<LearnedController> current = consumer;
        if (current != null && running) {
            try {
                current.accept(learnedController);
            } catch (RuntimeException e) {
                log.error("MIDI learn: listener error", e);
            }
        }
    }

    private record Context(Role role, String deviceName, String portName, boolean rawPort,
                           MidiDeviceDefinition device) {
    }

    private record PortCandidate(String portName, MidiInPort port, List<Context> contexts) {
    }

    private record OpenAttempt(String portName, List<Context> contexts, PortBinding binding, String warning) {
        private static OpenAttempt failure(String portName, List<Context> contexts, String warning) {
            return new OpenAttempt(portName, contexts, null, warning);
        }
    }

    private static final class PortBinding {
        private final MidiInPort port;
        private final List<ContextState> contexts = new ArrayList<>();
        private final MidiLearnService service;
        private final com.hypercube.workshop.midiworkshop.api.listener.MidiListener listener;
        private volatile boolean active = true;

        private PortBinding(MidiInPort port, List<Context> contexts, MidiLearnService service) {
            this.port = port;
            this.service = service;
            contexts.forEach(context -> this.contexts.add(new ContextState(context, service, service.scheduler)));
            this.listener = (device, event) -> {
                if (active) {
                    handle(event);
                }
            };
        }

        private void deactivate() {
            active = false;
            contexts.forEach(ContextState::cancelPending);
        }

        private void handle(CustomMidiEvent event) {
            MidiMessage message = event.getMessage();
            if (!(message instanceof ShortMessage shortMessage)) {
                return;
            }
            if (shortMessage.getCommand() != ShortMessage.CONTROL_CHANGE) {
                return;
            }
            int data1 = shortMessage.getData1();
            int data2 = shortMessage.getData2();
            for (ContextState context : contexts) {
                try {
                    LearnedController learned = context.decode(data1, data2);
                    if (learned != null) {
                        service.emit(learned);
                    }
                } catch (RuntimeException e) {
                    log.error("MIDI learn: decode error on '{}'", port.getName(), e);
                }
            }
        }
    }

    private static final class ContextState {
        private final Context context;
        private final MidiLearnService service;
        private final ScheduledExecutorService scheduler;
        private final Map<ControllerKey, MidiDeviceController> byKey = new HashMap<>();
        private final List<MidiDeviceController> cc14Controllers = new ArrayList<>();
        private int nrpnMsbParam = -1;
        private int nrpnLsbParam = -1;
        private int rpnMsbParam = -1;
        private int rpnLsbParam = -1;
        private boolean rpnSelected;
        private int pendingCc14Msb = -1;
        private int pendingCc14Value = -1;
        private int pendingFabricatedCc = -1;
        private int pendingFabricatedValue = -1;
        private long pendingFabricatedSequence;
        private ScheduledFuture<?> pendingFabricatedFlush;

        private ContextState(Context context, MidiLearnService service, ScheduledExecutorService scheduler) {
            this.context = context;
            this.service = service;
            this.scheduler = scheduler;
            if (context.device() != null && context.device()
                    .getControllers() != null) {
                for (MidiDeviceController controller : context.device()
                        .getControllers()) {
                    if (controller == null) {
                        continue;
                    }
                    byKey.put(controller.getKey(), controller);
                    if (controller.getType() == ControllerValueType.CC_MSB_LSB) {
                        cc14Controllers.add(controller);
                    }
                }
            }
        }

        private synchronized LearnedController decode(int data1, int data2) {
            if (data1 == CustomMidiEvent.NRPN_MSB_PARAM) {
                flushPendingFabricated();
                rpnSelected = false;
                nrpnMsbParam = data2;
                return null;
            }
            if (data1 == CustomMidiEvent.NRPN_LSB_PARAM) {
                flushPendingFabricated();
                rpnSelected = false;
                nrpnLsbParam = data2;
                return null;
            }
            if (data1 == CustomMidiEvent.RPN_MSB_PARAM) {
                flushPendingFabricated();
                rpnSelected = true;
                rpnMsbParam = data2;
                return null;
            }
            if (data1 == CustomMidiEvent.RPN_LSB_PARAM) {
                flushPendingFabricated();
                rpnSelected = true;
                rpnLsbParam = data2;
                return null;
            }
            if (data1 == CustomMidiEvent.NRPN_MSB_VALUE || data1 == CustomMidiEvent.NRPN_LSB_VALUE) {
                flushPendingFabricated();
                return decodeParameter(rpnSelected, data2);
            }
            return decodeCc(data1, data2);
        }

        private LearnedController decodeCc(int cc, int value) {
            MidiDeviceController cc7 = byKey.get(key(ControllerValueType.CC, cc));
            if (cc7 != null) {
                flushPendingFabricated();
                pendingCc14Msb = -1;
                return emit(cc7, value);
            }
            if (pendingCc14Msb != -1) {
                int msb = pendingCc14Msb;
                int msbValue = pendingCc14Value;
                pendingCc14Msb = -1;
                MidiDeviceController cc14 = cc14Controllers.stream()
                        .filter(controller -> controller.getMSB() == msb && controller.getLSB() == cc)
                        .findFirst()
                        .orElse(null);
                if (cc14 != null) {
                    flushPendingFabricated();
                    int combined = (msbValue << 7) | value;
                    return emit(cc14, combined);
                }
            }
            MidiDeviceController cc14 = cc14Controllers.stream()
                    .filter(controller -> controller.getMSB() == cc)
                    .findFirst()
                    .orElse(null);
            if (cc14 != null) {
                flushPendingFabricated();
                pendingCc14Msb = cc;
                pendingCc14Value = value;
                return null;
            }
            if (cc >= 0 && cc < 64) {
                return decodeUnknownPair(cc, value);
            }
            flushPendingFabricated();
            return emit(fabricateCc(cc), value);
        }

        /**
         * Standard MIDI convention pairs MSB CC 0-31 with LSB CC 32-63 at offset +32. For an
         * undeclared controller we buffer the first CC briefly and combine the pair when the
         * complementary CC arrives; otherwise the buffered CC is emitted alone after the delay.
         */
        private LearnedController decodeUnknownPair(int cc, int value) {
            if (pendingFabricatedCc != -1) {
                int firstCc = pendingFabricatedCc;
                int firstValue = pendingFabricatedValue;
                cancelPendingFabricatedFlush();
                pendingFabricatedCc = -1;
                if (isCcPair(firstCc, cc)) {
                    int msb = firstCc < 32 ? firstCc : cc;
                    int lsb = firstCc < 32 ? cc : firstCc;
                    int msbValue = firstCc < 32 ? firstValue : value;
                    int lsbValue = firstCc < 32 ? value : firstValue;
                    return emit(fabricateCc14(msb, lsb), (msbValue << 7) | lsbValue);
                }
                service.emit(emit(fabricateCc(firstCc), firstValue));
            }
            pendingFabricatedCc = cc;
            pendingFabricatedValue = value;
            long sequence = ++pendingFabricatedSequence;
            pendingFabricatedFlush = scheduler.schedule(() -> flushPendingFabricated(cc, value, sequence),
                    UNKNOWN_CC_PAIR_DELAY_MS, TimeUnit.MILLISECONDS);
            return null;
        }

        private static boolean isCcPair(int first, int second) {
            return Math.abs(first - second) == 32 && (first < 32 || second < 32);
        }

        private synchronized void flushPendingFabricated() {
            if (pendingFabricatedCc != -1) {
                int cc = pendingFabricatedCc;
                int value = pendingFabricatedValue;
                cancelPendingFabricatedFlush();
                pendingFabricatedCc = -1;
                service.emit(emit(fabricateCc(cc), value));
            }
        }

        private synchronized void flushPendingFabricated(int cc, int value, long sequence) {
            if (pendingFabricatedCc == cc && pendingFabricatedValue == value && pendingFabricatedSequence == sequence) {
                pendingFabricatedFlush = null;
                pendingFabricatedCc = -1;
                service.emit(emit(fabricateCc(cc), value));
            }
        }

        private void cancelPendingFabricatedFlush() {
            if (pendingFabricatedFlush != null) {
                pendingFabricatedFlush.cancel(false);
                pendingFabricatedFlush = null;
            }
        }

        private synchronized void cancelPending() {
            cancelPendingFabricatedFlush();
            pendingFabricatedCc = -1;
            pendingCc14Msb = -1;
        }

        private LearnedController decodeParameter(boolean rpn, int value) {
            int msbParam = rpn ? rpnMsbParam : nrpnMsbParam;
            int lsbParam = rpn ? rpnLsbParam : nrpnLsbParam;
            boolean hasMsbParam = msbParam != -1;
            boolean hasLsbParam = lsbParam != -1;
            if (!hasMsbParam && !hasLsbParam) {
                return null;
            }
            boolean both = hasMsbParam && hasLsbParam;
            int paramId = both ? (msbParam << 8) | lsbParam
                    : (hasMsbParam ? msbParam : lsbParam);
            ControllerValueType type14 = rpn ? ControllerValueType.RPN_MSB_LSB : ControllerValueType.NRPN_MSB_LSB;
            ControllerValueType typeMsb = rpn ? ControllerValueType.RPN_MSB : ControllerValueType.NRPN_MSB;
            ControllerValueType typeLsb = rpn ? ControllerValueType.RPN_LSB : ControllerValueType.NRPN_LSB;
            MidiDeviceController controller = null;
            if (both) {
                controller = byKey.get(key(type14, paramId));
            }
            if (controller == null) {
                controller = byKey.get(key(typeMsb, paramId));
            }
            if (controller == null) {
                controller = byKey.get(key(typeLsb, paramId));
            }
            if (controller == null) {
                controller = fabricateParameter(rpn, both, hasMsbParam, paramId);
            }
            return emit(controller, value);
        }

        private LearnedController emit(MidiDeviceController controller, int value) {
            return new LearnedController(context.role(), context.deviceName(), context.portName(),
                    context.rawPort(), controller, value);
        }

        private MidiDeviceController fabricateCc(int cc) {
            String identity = hex(cc, 2);
            return new MidiDeviceController(ControllerValueType.CC,
                    MidiControlNames.nameOrFallback(cc), identity, 0, 127);
        }

        private MidiDeviceController fabricateCc14(int msb, int lsb) {
            String identity = hex(msb, 2) + hex(lsb, 2);
            String name = MidiControlNames.findName(msb)
                    .map(value -> value.replace(" (MSB)", ""))
                    .orElse("CC 0x" + identity);
            return new MidiDeviceController(ControllerValueType.CC, name, identity, 0, 16383);
        }

        private MidiDeviceController fabricateParameter(boolean rpn, boolean both, boolean hasMsbParam, int paramId) {
            String prefix = rpn ? "RPN" : "NRPN";
            if (both) {
                String identity = hex(paramId, 4);
                ControllerValueType type = rpn ? ControllerValueType.RPN_MSB_LSB : ControllerValueType.NRPN_MSB_LSB;
                return new MidiDeviceController(type, prefix + " 0x" + identity, identity, 0, 16383);
            }
            ControllerValueType type = rpn
                    ? (hasMsbParam ? ControllerValueType.RPN_MSB : ControllerValueType.RPN_LSB)
                    : (hasMsbParam ? ControllerValueType.NRPN_MSB : ControllerValueType.NRPN_LSB);
            String identity = hex(paramId, 2);
            return new MidiDeviceController(type, prefix + " 0x" + identity, identity, 0, 127);
        }

        private static ControllerKey key(ControllerValueType type, int id) {
            return new ControllerKey(type, Integer.toHexString(id)
                    .toUpperCase(Locale.ROOT));
        }

        private static String hex(int value, int width) {
            return String.format("%0" + width + "X", value);
        }
    }
}
