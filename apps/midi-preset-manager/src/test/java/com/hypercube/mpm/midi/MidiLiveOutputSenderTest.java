package com.hypercube.mpm.midi;

import com.hypercube.workshop.midiworkshop.api.CustomMidiEvent;
import com.hypercube.workshop.midiworkshop.api.midi.bandwidth.MidiBandwidthService;
import com.hypercube.workshop.midiworkshop.api.ports.local.out.MidiOutPort;
import com.hypercube.workshop.midiworkshop.api.sysex.library.device.MidiDeviceDefinition;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import javax.sound.midi.InvalidMidiDataException;
import javax.sound.midi.ShortMessage;
import javax.sound.midi.SysexMessage;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

class MidiLiveOutputSenderTest {
    private MidiBandwidthService bandwidthService;
    private MidiLiveOutputSender sender;
    private MidiOutPort port;

    @BeforeEach
    void setUp() {
        bandwidthService = new MidiBandwidthService();
        sender = new MidiLiveOutputSender(bandwidthService);
        port = mock(MidiOutPort.class);
        when(port.getName()).thenReturn("Out Synth");
    }

    @AfterEach
    void tearDown() {
        bandwidthService.stop();
    }

    @Test
    void throttlesControlChangesWhenDeviceDeclaresBandwidth() throws Exception {
        MidiDeviceDefinition device = deviceWithBandwidth(1);
        CustomMidiEvent first = cc(1);
        CustomMidiEvent second = cc(2);

        sender.send(device, port, first);
        sender.send(device, port, second);

        verify(port).send(first);
        verify(port, never()).send(second);
        verify(port, times(1)).send(any(CustomMidiEvent.class));
        verify(port, atLeastOnce()).getName();
        assertEquals(1, bandwidthService.getGateCount());
    }

    @Test
    void throttlesSysexWhenDeviceDeclaresBandwidth() throws Exception {
        MidiDeviceDefinition device = deviceWithBandwidth(1);
        CustomMidiEvent first = sysex();
        CustomMidiEvent second = sysex();

        sender.send(device, port, first);
        sender.send(device, port, second);

        verify(port).send(first);
        verify(port, never()).send(second);
    }

    @Test
    void sendsMultiFrameSysexBatchesAtomicallyWhenThrottling() throws Exception {
        MidiDeviceDefinition device = deviceWithBandwidth(1);
        CustomMidiEvent coarse = sysex();
        CustomMidiEvent fine = sysex();
        CustomMidiEvent droppedCoarse = sysex();
        CustomMidiEvent droppedFine = sysex();

        sender.send(device, port, List.of(coarse, fine));

        verify(port).send(coarse);
        verify(port).send(fine);
        verify(port, times(2)).send(any(CustomMidiEvent.class));

        sender.send(device, port, List.of(droppedCoarse, droppedFine));
        verify(port, never()).send(droppedCoarse);
        verify(port, never()).send(droppedFine);
    }

    @Test
    void bypassesThrottlingWithoutBandwidth() throws Exception {
        MidiDeviceDefinition device = deviceWithBandwidth(null);
        CustomMidiEvent cc = cc(1);

        sender.send(device, port, cc);

        verify(port).send(cc);
        assertEquals(0, bandwidthService.getGateCount());
    }

    @Test
    void bypassesThrottlingWhenBandwidthIsZero() throws Exception {
        MidiDeviceDefinition device = deviceWithBandwidth(0);
        CustomMidiEvent cc = cc(1);

        sender.send(device, port, cc);

        verify(port).send(cc);
        assertEquals(0, bandwidthService.getGateCount());
    }

    @Test
    void bypassesNonControllerMessages() throws Exception {
        MidiDeviceDefinition device = deviceWithBandwidth(1);
        CustomMidiEvent note = new CustomMidiEvent(new ShortMessage(ShortMessage.NOTE_ON, 0, 60, 100));

        sender.send(device, port, note);

        verify(port).send(note);
        assertEquals(0, bandwidthService.getGateCount());
    }

    @Test
    void releasesGates() throws Exception {
        MidiDeviceDefinition device = deviceWithBandwidth(1);
        sender.send(device, port, cc(1));
        assertEquals(1, bandwidthService.getGateCount());

        sender.release("Out Synth");
        assertEquals(0, bandwidthService.getGateCount());

        sender.send(device, port, cc(2));
        assertEquals(1, bandwidthService.getGateCount());
        sender.releaseAll();
        assertEquals(0, bandwidthService.getGateCount());
    }

    private static MidiDeviceDefinition deviceWithBandwidth(Integer bandwidth) {
        MidiDeviceDefinition device = new MidiDeviceDefinition();
        device.setDeviceName("Synth");
        device.setOutputBandWidth(bandwidth);
        return device;
    }

    private static CustomMidiEvent cc(int value) throws InvalidMidiDataException {
        return new CustomMidiEvent(new ShortMessage(ShortMessage.CONTROL_CHANGE, 0, 7, value));
    }

    private static CustomMidiEvent sysex() throws InvalidMidiDataException {
        byte[] data = new byte[]{(byte) 0xF0, 0x01, 0x02, (byte) 0xF7};
        return new CustomMidiEvent(new SysexMessage(data, data.length));
    }
}
