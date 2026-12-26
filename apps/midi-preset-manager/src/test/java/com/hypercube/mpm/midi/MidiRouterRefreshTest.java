package com.hypercube.mpm.midi;

import com.hypercube.mpm.config.ConfigurationService;
import com.hypercube.mpm.config.ProjectConfiguration;
import com.hypercube.workshop.midiworkshop.api.MidiPortsManager;
import com.hypercube.workshop.midiworkshop.api.listener.MidiListener;
import com.hypercube.workshop.midiworkshop.api.midi.bandwidth.MidiBandwidthService;
import com.hypercube.workshop.midiworkshop.api.ports.local.in.MidiInPort;
import com.hypercube.workshop.midiworkshop.api.ports.local.out.MidiOutPort;
import com.hypercube.workshop.midiworkshop.api.sysex.library.MidiDeviceLibrary;
import com.hypercube.workshop.midiworkshop.api.sysex.library.device.MidiDeviceDefinition;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class MidiRouterRefreshTest {
    @Test
    void dawBindingsAreIdempotentAndReplacedWhenThePortsAreRecreated() {
        TestContext context = new TestContext();
        MidiInPort firstInput = input("DAW IN");
        MidiOutPort firstOutput = output("OUT");
        MidiInPort secondInput = input("DAW IN");
        MidiOutPort secondOutput = output("OUT");
        when(context.ports.getInput("DAW IN")).thenReturn(Optional.of(firstInput));
        when(context.ports.getOutput("OUT")).thenReturn(Optional.of(firstOutput));

        context.router.listenDawOutputs();
        context.router.listenDawOutputs();

        verify(firstInput, times(1)).open();
        verify(firstInput, times(1)).addListener(any(MidiListener.class));

        when(context.ports.getInput("DAW IN")).thenReturn(Optional.of(secondInput));
        when(context.ports.getOutput("OUT")).thenReturn(Optional.of(secondOutput));

        context.router.listenDawOutputs();

        verify(firstInput).removeListener(any(MidiListener.class));
        verify(firstInput).close();
        verify(secondInput).open();
        verify(secondInput).addListener(any(MidiListener.class));
    }

    @Test
    void masterInputsThatAppearInALaterScanAreOpenedAndListenedTo() {
        TestContext context = new TestContext();
        context.configuration.setSelectedInputs(List.of("Synth"));
        MidiInPort input = input("IN");
        when(context.ports.getInput("IN")).thenReturn(Optional.empty());

        assertDoesNotThrow(() -> context.router.changeMasterInputs(List.of("Synth")));
        verify(input, times(0)).open();

        when(context.ports.getInput("IN")).thenReturn(Optional.of(input));
        context.router.refreshPorts();

        verify(input).open();
        verify(input).addListener(any(MidiListener.class));
    }

    private static MidiInPort input(String name) {
        MidiInPort port = mock(MidiInPort.class);
        when(port.getName()).thenReturn(name);
        return port;
    }

    private static MidiOutPort output(String name) {
        MidiOutPort port = mock(MidiOutPort.class);
        when(port.getName()).thenReturn(name);
        return port;
    }

    private static MidiDeviceDefinition device(String name) {
        MidiDeviceDefinition definition = new MidiDeviceDefinition();
        definition.setDeviceName(name);
        return definition;
    }

    private static final class TestContext {
        final ConfigurationService configurationService = mock(ConfigurationService.class);
        final com.hypercube.mpm.config.MpmSettingsService mpmSettingsService = mock(com.hypercube.mpm.config.MpmSettingsService.class);
        final ProjectConfiguration configuration = new ProjectConfiguration();
        final MidiPortsManager ports = mock(MidiPortsManager.class);
        final MidiDeviceLibrary library = mock(MidiDeviceLibrary.class);
        final MidiRouter router;

        TestContext() {
            configuration.setMidiPortsManager(ports);
            configuration.setMidiDeviceLibrary(library);
            when(configurationService.getProjectConfiguration()).thenReturn(configuration);
            when(mpmSettingsService.getModulationMatrices()).thenReturn(List.of());
            MidiDeviceDefinition daw = device(MidiDeviceDefinition.DAW_DEVICE_NAME);
            MidiDeviceDefinition synth = device("Synth");
            synth.setDawMidiDevice("DAW IN");
            synth.setOutputMidiDevice("OUT");
            synth.setInputMidiDevice("IN");
            Map<String, MidiDeviceDefinition> devices = new LinkedHashMap<>();
            devices.put(daw.getDeviceName(), daw);
            devices.put(synth.getDeviceName(), synth);
            when(library.getDevices()).thenReturn(devices);
            when(library.getDevice(MidiDeviceDefinition.DAW_DEVICE_NAME)).thenReturn(Optional.of(daw));
            when(library.getDevice("Synth")).thenReturn(Optional.of(synth));
            router = new MidiRouter(configurationService, mpmSettingsService, mock(MidiBandwidthService.class));
        }
    }
}
