package com.hypercube.workshop.midiworkshop.api;

import com.hypercube.workshop.midiworkshop.api.ports.local.in.MidiInPort;
import com.hypercube.workshop.midiworkshop.api.ports.local.out.MidiOutPort;
import org.junit.jupiter.api.Test;

import javax.sound.midi.MidiDevice;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class MidiPortsManagerScanTest {
    private static final String NETWORK_OUTPUT = "127.0.0.1:10192:Mock";

    @Test
    void firstScanAddsHardwarePorts() {
        MidiPortsManager manager = new MidiPortsManager();

        MidiPortsManager.PortsScan scan = manager.refreshHardwareDevices(List.of(bidirectionalDevice("Port A")));

        assertEquals(1, scan.addedInputs()
                .size());
        assertEquals(1, scan.addedOutputs()
                .size());
        assertTrue(scan.removedInputs()
                .isEmpty());
        assertTrue(scan.replacedOutputs()
                .isEmpty());
        assertEquals("Port A", manager.getInputs()
                .getFirst()
                .getName());
        assertEquals("Port A", manager.getOutputs()
                .getFirst()
                .getName());
    }

    @Test
    void rescanReplacesHardwareWrappersAndKeepsNetworkPorts() {
        MidiPortsManager manager = new MidiPortsManager();
        manager.refreshHardwareDevices(List.of(bidirectionalDevice("Port A")));
        MidiInPort firstInput = manager.getInput("Port A")
                .orElseThrow();
        MidiOutPort firstOutput = manager.getOutput("Port A")
                .orElseThrow();
        MidiOutPort networkOutput = manager.getOutput(NETWORK_OUTPUT)
                .orElseThrow();

        MidiPortsManager.PortsScan scan = manager.refreshHardwareDevices(List.of(bidirectionalDevice("Port A")));

        assertEquals(1, scan.replacedInputs()
                .size());
        assertEquals(1, scan.replacedOutputs()
                .size());
        assertTrue(scan.addedInputs()
                .isEmpty());
        assertTrue(scan.removedOutputs()
                .isEmpty());
        assertNotSame(firstInput, manager.getInput("Port A")
                .orElseThrow());
        assertNotSame(firstOutput, manager.getOutput("Port A")
                .orElseThrow());
        assertSame(networkOutput, manager.getOutput(NETWORK_OUTPUT)
                .orElseThrow());
    }

    @Test
    void removedHardwarePortsAreClosedAndDropped() {
        MidiPortsManager manager = new MidiPortsManager();
        manager.refreshHardwareDevices(List.of(bidirectionalDevice("Port A")));

        MidiPortsManager.PortsScan scan = manager.refreshHardwareDevices(List.of());

        assertEquals(1, scan.removedInputs()
                .size());
        assertEquals(1, scan.removedOutputs()
                .size());
        assertTrue(manager.getInputs()
                .isEmpty());
        assertTrue(manager.getOutputs()
                .isEmpty());
        assertTrue(scan.hasChanges());
    }

    @Test
    void deviceWithoutTransmitterIsReportedAsOutputOnly() {
        MidiPortsManager manager = new MidiPortsManager();
        MidiDevice device = mock(MidiDevice.class);
        when(device.getDeviceInfo()).thenReturn(info("Keyboard"));
        when(device.getMaxReceivers()).thenReturn(-1);
        when(device.getMaxTransmitters()).thenReturn(0);

        MidiPortsManager.PortsScan scan = manager.refreshHardwareDevices(List.of(device));

        assertEquals(1, scan.addedOutputs()
                .size());
        assertTrue(scan.addedInputs()
                .isEmpty());
        assertTrue(manager.getInputs()
                .isEmpty());
    }

    private MidiDevice bidirectionalDevice(String name) {
        MidiDevice device = mock(MidiDevice.class);
        when(device.getDeviceInfo()).thenReturn(info(name));
        when(device.getMaxReceivers()).thenReturn(1);
        when(device.getMaxTransmitters()).thenReturn(1);
        return device;
    }

    private MidiDevice.Info info(String name) {
        return new MidiDevice.Info(name, "Vendor", "Description", "1.0") {
        };
    }
}
