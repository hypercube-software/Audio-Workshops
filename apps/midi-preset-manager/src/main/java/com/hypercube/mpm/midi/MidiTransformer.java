package com.hypercube.mpm.midi;

import com.hypercube.workshop.midiworkshop.api.CustomMidiEvent;
import com.hypercube.workshop.midiworkshop.api.MidiControlNames;
import com.hypercube.workshop.midiworkshop.api.sysex.library.device.ControllerValueType;
import com.hypercube.workshop.midiworkshop.api.sysex.library.device.MidiControllerValue;
import com.hypercube.workshop.midiworkshop.api.sysex.library.device.MidiDeviceController;
import com.hypercube.workshop.midiworkshop.api.sysex.library.device.MidiDeviceDefinition;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;

import javax.sound.midi.InvalidMidiDataException;
import javax.sound.midi.MidiMessage;
import javax.sound.midi.ShortMessage;
import java.util.*;
import java.util.function.Consumer;

/**
 * This class convert an incoming stream of controllers to a new one according to a specifications in {@link MidiDeviceDefinition#getControllers()}
 * <ul>
 *     <li>It is very important to understand <b>this class is statefull</b>. We need to keep track of what we receive to generate the output events</li>
 *     <li>For instance a 14 bits NRPN id, followed by a 14 bits NRPN value, take 4 MIDI events to be detected</li>
 *     <li>this mean the method {@link #transform(int, CustomMidiEvent)} can return an empty list before outputting something</li>
 * </ul>
 */
@Slf4j
public class MidiTransformer {
    /**
     * Which "jargon" we are reading for
     */
    @Getter
    private final MidiDeviceDefinition inputDevice;
    /**
     * Which "jargon" we are translating to
     */
    @Getter
    private final MidiDeviceDefinition outputDevice;
    /**
     * Used by the GUI to display CC/NRPN ids to the end user (it's just informative)
     */
    private final MidiTransformerListener listener;
    private final Consumer<MidiControllerValueEvent> valueListener;
    /**
     * Keep track of 14 bits controllers
     */
    private final MidiTransformerState midiTransformerState = new MidiTransformerState();
    /**
     * 14 bits to 7 bits CC mapping
     */
    private final Set<Integer> ccMSB = new HashSet<>();
    /**
     * 14 bits to 7 bits CC mapping
     * Gives the MSB CC id bound to an LSB CC id
     */
    private final Map<Integer, Integer> ccLSBtoMSB = new HashMap<>();
    /**
     * 14 bits to 7 bits CC mapping
     * Gives the MSB CC value bound to an MSB CC id
     */
    private final Map<Integer, Integer> ccMSBtoValue = new HashMap<>();
    /**
     * Which mappings must be applied given an incoming controller event. A source controller can
     * be mapped to several target parameters (1 to N).
     */
    private final Map<MidiControllerId, List<MidiControllerMapping>> mappings = new HashMap<>();
    /**
     * Try to not create an empty list on each call :-)
     */
    private final List<CustomMidiEvent> empty = List.of();

    public MidiTransformer(MidiDeviceDefinition inputDevice, MidiDeviceDefinition outputDevice, MidiTransformerListener listener) {
        this(inputDevice, outputDevice, listener, ModulationMatrixResolver.autoMappings(inputDevice, outputDevice), null);
    }

    public MidiTransformer(MidiDeviceDefinition inputDevice, MidiDeviceDefinition outputDevice, MidiTransformerListener listener,
                           List<MidiControllerMapping> controllerMappings) {
        this(inputDevice, outputDevice, listener, controllerMappings, null);
    }

    public MidiTransformer(MidiDeviceDefinition inputDevice, MidiDeviceDefinition outputDevice, MidiTransformerListener listener,
                           List<MidiControllerMapping> controllerMappings,
                           Consumer<MidiControllerValueEvent> valueListener) {
        this.inputDevice = inputDevice;
        this.outputDevice = outputDevice;
        this.listener = listener;
        this.valueListener = valueListener;
        controllerMappings.forEach(this::addControllerMapping);
    }

    /**
     * Update the hashmap according to the declared mapping
     */
    public void addControllerMapping(MidiControllerMapping mapping) {
        var src = mapping.getSrc();
        var dst = mapping.getDst();
        log.info("\tcontroller mapping: {} => {}", src.toString(), dst.toString());
        mappings.computeIfAbsent(mapping.getId(), id -> new ArrayList<>())
                .add(mapping);
        if (src.getType() == ControllerValueType.CC_MSB_LSB) {
            ccLSBtoMSB.put(src.getLSB(), src.getMSB());
            ccMSB.add(src.getMSB());
        }
    }

    /**
     * This is the main method, transforming on the fly incoming events to new ones.
     * <ul>
     *     <li>It has to go fast</li>
     *     <li>It is a state machine based on the state {@link #midiTransformerState}</li>
     * </ul>>
     */
    public List<CustomMidiEvent> transform(int outputChannel, CustomMidiEvent event) {

        MidiMessage msg = event.getMessage();

        byte[] inComingPayload = msg
                .getMessage();
        int command = inComingPayload[0] & 0xF0;
        if (inComingPayload.length != 3 || command == 0xF0 || command == 0xE0) {
            return List.of(event); // Active Sensing, Pitch bend, System or SysEx are untouched
        }
        int inputChannel = inComingPayload[0] & 0x0F;
        int data1 = inComingPayload.length > 1 ? inComingPayload[1] & 0xFF : 0;
        int data2 = inComingPayload.length > 2 ? inComingPayload[2] & 0xFF : 0;
        if (outputChannel == -1) {
            outputChannel = inputChannel;
        }
        try {
            if (command == ShortMessage.CONTROL_CHANGE) {
                if (data1 == 0x63) { // NRPN MSB PARAM
                    midiTransformerState.selectNRPN();
                    midiTransformerState.nrpnMSBParam = data2;
                } else if (data1 == 0x62) {  // NRPN LSB PARAM
                    midiTransformerState.selectNRPN();
                    midiTransformerState.nrpnLSBParam = data2;
                } else if (data1 == 0x65) { // RPN MSB PARAM
                    midiTransformerState.selectRPN();
                    midiTransformerState.rpnMSBParam = data2;
                } else if (data1 == 0x64) { // RPN LSB PARAM
                    midiTransformerState.selectRPN();
                    midiTransformerState.rpnLSBParam = data2;
                } else if (data1 == 0x06) {  // Data Entry MSB
                    midiTransformerState.setActiveMsbValue(data2);
                    return onParamValue(outputChannel);
                } else if (data1 == 0x26) {  // Data Entry LSB
                    midiTransformerState.setActiveLsbValue(data2);
                    return onParamValue(outputChannel);
                } else {
                    int ccId = data1; // MSB or LSB, we don't know yet
                    int ccValue7Bits = data2;
                    Integer msbId = ccLSBtoMSB.get(ccId);
                    if (msbId != null) {
                        // ccId is the LSB, we can map the 14 bits CC to 7 bits now
                        return onDoubleCC(outputChannel, msbId, ccId, ccValue7Bits);
                    } else if (ccMSB.contains(ccId)) {
                        // ccId is the MSB, we store its value for later
                        ccMSBtoValue.put(ccId, ccValue7Bits); // save this cc for the DoubleCC recognition
                    } else {
                        return onSingleCC(outputChannel, ccId, ccValue7Bits);
                    }
                }
            } else {
                // Typically notes
                return List.of(new CustomMidiEvent(new ShortMessage(command, outputChannel, data1, data2)));
            }
        } catch (InvalidMidiDataException e) {
            log.error("Unexpected error", e);
        }
        return empty;
    }

    /**
     * Notify the GUI for a newly detected controller
     */
    private void notifyListener(String msg) {
        Optional.ofNullable(listener)
                .ifPresent(l -> l.onControllerEvent("%s %s".formatted(Optional.ofNullable(inputDevice)
                        .map(MidiDeviceDefinition::getDeviceName)
                        .orElse("?"), msg)));
    }

    private String inputControllerName(ControllerValueType type, int id, String fallback) {
        if (inputDevice != null && inputDevice.getControllers() != null) {
            for (MidiDeviceController controller : inputDevice.getControllers()) {
                if (controller != null && controller.getType() == type && controller.getId() == id) {
                    return controller.getName();
                }
            }
        }
        return fallback;
    }

    private void notifyControllerValue(MidiControllerMapping mapping, MidiControllerValue inputValue, MidiControllerValue outputValue) {
        if (valueListener == null) {
            return;
        }
        var src = mapping.getSrc();
        var dst = mapping.getDst();
        int sourceValue = src.isSigned() ? inputValue.to32bitsSignedValue() : inputValue.to32BitsUnsignedValue();
        int targetValue = dst.isSigned() ? outputValue.to32bitsSignedValue() : outputValue.to32BitsUnsignedValue();
        try {
            valueListener.accept(new MidiControllerValueEvent(
                    Optional.ofNullable(inputDevice)
                            .map(MidiDeviceDefinition::getDeviceName)
                            .orElse(null),
                    src,
                    sourceValue,
                    Optional.ofNullable(outputDevice)
                            .map(MidiDeviceDefinition::getDeviceName)
                            .orElse(null),
                    dst,
                    targetValue));
        } catch (RuntimeException e) {
            log.warn("Unable to notify controller value for {}", dst.getName(), e);
        }
    }

    /**
     * Called when a 7 bits CC is detected
     */
    private List<CustomMidiEvent> onSingleCC(int outputChannel, int ccId, int lsbValue) throws InvalidMidiDataException {
        List<MidiControllerMapping> activeMappings = mappings.get(new MidiControllerId(ControllerValueType.CC, ccId));
        boolean hasMapping = activeMappings != null && !activeMappings.isEmpty();
        String name = hasMapping
                ? activeMappings.getFirst()
                        .getSrc()
                        .getName()
                : inputControllerName(ControllerValueType.CC, ccId, MidiControlNames.nameOrFallback(ccId));
        notifyListener("%s = %d".formatted(name, lsbValue));
        return hasMapping
                ? mapAndRescaleControllerValues(outputChannel, activeMappings, new MidiControllerValue(0, lsbValue))
                : empty;
    }

    /**
     * Called when a 14 bits CC is detected
     */
    private List<CustomMidiEvent> onDoubleCC(int outputChannel, int msbId, int lsbId, int lsbValue) throws InvalidMidiDataException {
        int msbValue = ccMSBtoValue.get(msbId); // retrieve the first CC
        int value14bits = (msbValue << 7) + lsbValue; // merge it with the second CC
        int ccId = msbId << 8 | lsbId;
        List<MidiControllerMapping> activeMappings = mappings.get(new MidiControllerId(ControllerValueType.CC_MSB_LSB, ccId));
        boolean hasMapping = activeMappings != null && !activeMappings.isEmpty();
        String name = hasMapping
                ? activeMappings.getFirst()
                        .getSrc()
                        .getName()
                : inputControllerName(ControllerValueType.CC_MSB_LSB, ccId,
                        MidiControlNames.nameOrFallback(msbId));
        notifyListener("%s = %d".formatted(name, value14bits));
        return hasMapping
                ? mapAndRescaleControllerValues(outputChannel, activeMappings, new MidiControllerValue(msbValue, lsbValue))
                : empty;
    }

    /**
     * Called when a 7 or 14 bits NRPN or RPN value is detected.
     * <p>Some devices don't send the parameter id for each value, they send the id one time
     * because it is enough. Also some devices send only the MSB value, only the LSB value, or
     * both (14 bits values).</p>
     * <ul>
     *     <li>MSB value is the coarse value</li>
     *     <li>LSB value is the fine value</li>
     * </ul>
     */
    private List<CustomMidiEvent> onParamValue(int outputChannel) throws InvalidMidiDataException {
        boolean rpn = midiTransformerState.isRpnSelected();
        ControllerValueType msbLsbType = rpn ? ControllerValueType.RPN_MSB_LSB : ControllerValueType.NRPN_MSB_LSB;
        ControllerValueType msbType = rpn ? ControllerValueType.RPN_MSB : ControllerValueType.NRPN_MSB;
        ControllerValueType lsbType = rpn ? ControllerValueType.RPN_LSB : ControllerValueType.NRPN_LSB;
        String prefix = rpn ? "RPN" : "NRPN";
        int paramId = midiTransformerState.getActiveParamId();
        int value7bits = midiTransformerState.getValue7Bits();
        int value = midiTransformerState.value14BitReady() ? midiTransformerState.getValue14Bits() : value7bits;

        if (paramId != -1) {
            if (midiTransformerState.isActiveParamId14Bits()) {
                String name = inputControllerName(msbLsbType, paramId,
                        inputControllerName(msbType, paramId,
                                "%s 0x%04X".formatted(prefix, midiTransformerState.getActiveRealParamId())));
                notifyListener("%s = %d".formatted(name, value));
            } else {
                ControllerValueType paramType = midiTransformerState.hasActiveMsbParam() ? msbType : lsbType;
                String name = inputControllerName(paramType, paramId,
                        "%s 0x%02X".formatted(prefix, midiTransformerState.getActiveRealParamId()));
                notifyListener("%s = %d".formatted(name, value));
            }
        }
        if (midiTransformerState.value14BitReady()) {
            List<MidiControllerMapping> activeMappings = mappings.get(new MidiControllerId(msbLsbType, paramId));
            if (activeMappings == null || activeMappings.isEmpty()) {
                return empty;
            }
            int msbValue = midiTransformerState.getActiveMsbValue();
            int lsbValue = midiTransformerState.getActiveLsbValue();
            midiTransformerState.consumeParamValue();
            return mapAndRescaleControllerValues(outputChannel, activeMappings,
                    new MidiControllerValue(msbValue, lsbValue));
        } else {
            List<MidiControllerMapping> activeMappings = mappings.get(new MidiControllerId(msbType, paramId));
            if (activeMappings == null || activeMappings.isEmpty()) {
                activeMappings = mappings.get(new MidiControllerId(lsbType, paramId));
            }
            if (activeMappings == null || activeMappings.isEmpty()) {
                return empty;
            }
            midiTransformerState.consumeParamValue();
            return mapAndRescaleControllerValues(outputChannel, activeMappings, new MidiControllerValue(0, value));
        }

    }

    /**
     * Apply every mapping attached to the same source controller (1 to N mapping).
     */
    private List<CustomMidiEvent> mapAndRescaleControllerValues(int outputChannel,
                                                                List<MidiControllerMapping> activeMappings,
                                                                MidiControllerValue inputValue) {
        if (activeMappings == null || activeMappings.isEmpty()) {
            return empty;
        }
        if (activeMappings.size() == 1) {
            return mapAndRescaleControllerValue(outputChannel, activeMappings.getFirst(), inputValue);
        }
        List<CustomMidiEvent> result = new ArrayList<>();
        for (MidiControllerMapping mapping : activeMappings) {
            result.addAll(mapAndRescaleControllerValue(outputChannel, mapping, inputValue));
        }
        return result;
    }

    /**
     * Once the controller is detected, we rescale its value to the target one
     */
    private List<CustomMidiEvent> mapAndRescaleControllerValue(int outputChannel, MidiControllerMapping mapping, MidiControllerValue inputValue) {
        int controllerId = mapping.getDst()
                .getId();
        var value = mapping.rescaleValue(inputValue);
        notifyControllerValue(mapping, inputValue, value);
        ControllerValueType dstType = mapping.getDst()
                .getType();
        boolean isParameterChange = mapping.getDst()
                .isNRPN() || mapping.getDst()
                .isRPN();
        boolean sameParam = midiTransformerState.currentOutputParamId == controllerId
                && midiTransformerState.currentOutputParamType == dstType;
        if (!sameParam && isParameterChange) {
            midiTransformerState.currentOutputParamId = controllerId;
            midiTransformerState.currentOutputParamType = dstType;
        }
        return switch (dstType) {
            case CC -> MidiControllerFactory.forge7BitsCC(outputChannel, controllerId, value);
            case CC_MSB_LSB -> MidiControllerFactory.forge14BitsCC(outputChannel, controllerId, value);
            case NRPN_MSB ->
                    MidiControllerFactory.forge7bitsNRPN(outputChannel, sameParam, controllerId, value, ControllerValueType.NRPN_MSB);
            case NRPN_LSB ->
                    MidiControllerFactory.forge7bitsNRPN(outputChannel, sameParam, controllerId, value, ControllerValueType.NRPN_LSB);
            case NRPN_MSB_LSB -> MidiControllerFactory.forge14bitsNRPN(outputChannel, sameParam, controllerId, value);
            case RPN_MSB ->
                    MidiControllerFactory.forge7bitsRPN(outputChannel, sameParam, controllerId, value, ControllerValueType.RPN_MSB);
            case RPN_LSB ->
                    MidiControllerFactory.forge7bitsRPN(outputChannel, sameParam, controllerId, value, ControllerValueType.RPN_LSB);
            case RPN_MSB_LSB -> MidiControllerFactory.forge14bitsRPN(outputChannel, sameParam, controllerId, value);
            case SYSEX -> MidiControllerFactory.forgeSYSEX(outputChannel, sameParam, mapping.getDst(), value);
        };

    }


}
