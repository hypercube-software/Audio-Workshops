package com.hypercube.mpm.midi;

import com.hypercube.mpm.config.ModulationMatrix;
import com.hypercube.workshop.midiworkshop.api.CustomMidiEvent;
import com.hypercube.workshop.midiworkshop.api.listener.MidiListener;
import com.hypercube.workshop.midiworkshop.api.ports.local.in.MidiInPort;
import com.hypercube.workshop.midiworkshop.api.ports.local.out.MidiOutPort;
import com.hypercube.workshop.midiworkshop.api.sysex.library.device.MidiDeviceDefinition;
import lombok.EqualsAndHashCode;
import lombok.Getter;

import java.io.Closeable;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

@EqualsAndHashCode(of = "name")
public final class RoutingSource implements Closeable {
    /**
     * Input device, can be null, in this case the source is just a midi port, no transformers can be used
     */
    @Getter
    private final MidiDeviceDefinition device;
    /**
     * Low level MIDI port (bound {@link #device} if not null)
     */
    private final MidiInPort port;
    /**
     * Name of the routing source (which is the port name)
     */
    private final String name;
    /**
     * RoutingSource towards secondary outputs (DAW) if {@link #device} is not null
     * <p>{@link MidiTransformer} are bound to a specific {@link MidiOutPort} name
     */
    private final Map<String, MidiTransformer> secondaryTransformers = new ConcurrentHashMap<>();

    public RoutingSource(MidiDeviceDefinition device, MidiInPort port) {
        this.device = device;
        this.port = port;
        if (port == null) {
            throw new IllegalArgumentException("Port cannot be null");
        }
        this.name = port.getName();
    }

    public boolean withDevice() {
        return device != null;
    }

    public void addListener(MidiListener listener) {
        port.addListener(listener);
    }

    public String getPortName() {
        return port.getName();
    }

    public boolean usesPort(MidiInPort candidate) {
        return port == candidate;
    }

    public void removeListener(MidiListener listener) {
        port.removeListener(listener);
    }

    public void addSecondaryOutputTransformer(MidiOutPort secondaryOutput, MidiDeviceDefinition dawDevice,
                                              MidiTransformerListener controllerMessageListener,
                                              List<ModulationMatrix> modulationMatrices) {
        secondaryTransformers
                .put(secondaryOutput.getName(), new MidiTransformer(device, dawDevice, controllerMessageListener,
                        ModulationMatrixResolver.resolve(device, dawDevice, modulationMatrices)));
    }

    public void refreshSecondaryTransformers(MidiTransformerListener controllerMessageListener,
                                             List<ModulationMatrix> modulationMatrices) {
        secondaryTransformers.replaceAll((name, transformer) -> new MidiTransformer(
                transformer.getInputDevice(),
                transformer.getOutputDevice(),
                controllerMessageListener,
                ModulationMatrixResolver.resolve(transformer.getInputDevice(), transformer.getOutputDevice(), modulationMatrices)));
    }

    public List<CustomMidiEvent> transformToSecondaryOutput(MidiOutPort secondaryOutput, int outputChannel, CustomMidiEvent event) {
        return secondaryTransformers
                .get(secondaryOutput.getName())
                .transform(outputChannel, event);
    }

    public void removeSecondaryTransformer(String secondaryOutputName) {
        secondaryTransformers.remove(secondaryOutputName);
    }

    public String getDeviceName() {
        return Optional.ofNullable(device)
                .map(MidiDeviceDefinition::getDeviceName)
                .orElse(null);
    }

    public void open() {
        port.open();
    }

    @Override
    public void close() throws IOException {
        port.close();
    }
}
