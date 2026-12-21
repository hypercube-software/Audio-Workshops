package com.hypercube.workshop.midiworkshop.api.ports.remote.server;

import com.hypercube.workshop.midiworkshop.api.MidiPortsManager;
import com.hypercube.workshop.midiworkshop.api.listener.MidiListener;
import com.hypercube.workshop.midiworkshop.api.ports.local.in.MidiInPort;
import com.hypercube.workshop.midiworkshop.api.sysex.library.MidiDeviceLibrary;
import com.hypercube.workshop.midiworkshop.api.sysex.library.device.MidiDeviceDefinition;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class NetworkServerRefreshTest {
    @Test
    void activeSessionIsBoundWhenItsDeviceBecomesAvailable() throws IOException {
        MidiDeviceLibrary library = mock(MidiDeviceLibrary.class);
        MidiPortsManager portsManager = mock(MidiPortsManager.class);
        MidiDeviceDefinition device = new MidiDeviceDefinition();
        device.setDeviceName("Mininova");
        device.setInputMidiDevice("Mininova IN");
        device.setOutputMidiDevice("Mininova OUT");
        long networkId = device.getDeviceNetworkId();
        when(library.getDeviceByNetworkId(networkId)).thenReturn(device);
        when(portsManager.getInput("Mininova IN")).thenReturn(Optional.empty());
        when(portsManager.getInput("debug")).thenReturn(Optional.empty());
        MidiInPort port = mock(MidiInPort.class);
        when(port.getName()).thenReturn("Mininova IN");
        NetworkServer server = new NetworkServer(new NetworkServerConfig(library, portsManager), "");
        NetworkServerSession session = new NetworkServerSession(null, networkId, null, 0);
        server.getSessions()
                .put(networkId, session);
        server.start(0);
        try {
            server.refreshSessions();
            verifyNoInteractions(port);

            when(portsManager.getInput("Mininova IN")).thenReturn(Optional.of(port));
            server.refreshSessions();

            assertSame(port, session.getHardwareMidiInPort());
            verify(port).open();
            verify(port).addListener(any(MidiListener.class));
        } finally {
            server.stop();
        }
    }

    @Test
    void activeSessionIsReboundWhenThePortInstanceChanges() throws IOException {
        MidiDeviceLibrary library = mock(MidiDeviceLibrary.class);
        MidiPortsManager portsManager = mock(MidiPortsManager.class);
        MidiDeviceDefinition device = new MidiDeviceDefinition();
        device.setDeviceName("Mininova");
        device.setInputMidiDevice("Mininova IN");
        long networkId = device.getDeviceNetworkId();
        when(library.getDeviceByNetworkId(networkId)).thenReturn(device);
        MidiInPort oldPort = mock(MidiInPort.class);
        when(oldPort.getName()).thenReturn("Mininova IN");
        when(oldPort.isOpen()).thenReturn(true);
        MidiInPort newPort = mock(MidiInPort.class);
        when(newPort.getName()).thenReturn("Mininova IN");
        when(portsManager.getInput("Mininova IN")).thenReturn(Optional.of(oldPort));
        NetworkServer server = new NetworkServer(new NetworkServerConfig(library, portsManager), "");
        NetworkServerSession session = new NetworkServerSession(null, networkId, null, 0);
        server.getSessions()
                .put(networkId, session);
        server.start(0);
        try {
            server.refreshSessions();
            assertSame(oldPort, session.getHardwareMidiInPort());

            when(portsManager.getInput("Mininova IN")).thenReturn(Optional.of(newPort));
            server.refreshSessions();

            verify(oldPort).removeListener(any(MidiListener.class));
            verify(oldPort).close();
            assertSame(newPort, session.getHardwareMidiInPort());
            verify(newPort).open();
            verify(newPort).addListener(any(MidiListener.class));
        } finally {
            server.stop();
        }
    }
}
