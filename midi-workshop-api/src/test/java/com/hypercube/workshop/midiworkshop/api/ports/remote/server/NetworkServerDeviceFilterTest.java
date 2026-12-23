package com.hypercube.workshop.midiworkshop.api.ports.remote.server;

import com.hypercube.workshop.midiworkshop.api.MidiPortsManager;
import com.hypercube.workshop.midiworkshop.api.sysex.library.MidiDeviceLibrary;
import com.hypercube.workshop.midiworkshop.api.sysex.library.device.MidiDeviceDefinition;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class NetworkServerDeviceFilterTest {
    @Test
    void nullFilterAllowsEveryDeviceAndAllowlistRestrictsIt() {
        MidiDeviceLibrary library = mock(MidiDeviceLibrary.class);
        MidiPortsManager portsManager = mock(MidiPortsManager.class);
        MidiDeviceDefinition mininova = new MidiDeviceDefinition();
        mininova.setDeviceName("Mininova");
        MidiDeviceDefinition summit = new MidiDeviceDefinition();
        summit.setDeviceName("Summit");
        long mininovaId = mininova.getDeviceNetworkId();
        when(library.getDeviceByNetworkId(mininovaId)).thenReturn(mininova);
        NetworkServer server = new NetworkServer(new NetworkServerConfig(library, portsManager), "");

        assertTrue(server.isDeviceAllowed(mininova));
        server.setAllowedDevices(List.of("Summit"));
        assertFalse(server.isDeviceAllowed(mininova));
        assertTrue(server.isDeviceAllowed(summit));

        server.setAllowedDevices(null);
        assertTrue(server.isDeviceAllowed(mininova));
    }

    @Test
    void disablingADeviceDisconnectsItsActiveSession() throws IOException {
        MidiDeviceLibrary library = mock(MidiDeviceLibrary.class);
        MidiPortsManager portsManager = mock(MidiPortsManager.class);
        MidiDeviceDefinition device = new MidiDeviceDefinition();
        device.setDeviceName("Mininova");
        long networkId = device.getDeviceNetworkId();
        when(library.getDeviceByNetworkId(networkId)).thenReturn(device);
        NetworkServer server = new NetworkServer(new NetworkServerConfig(library, portsManager), "");
        NetworkServerSession session = new NetworkServerSession(null, networkId, null, 0);
        server.getSessions()
                .put(networkId, session);
        server.start(0);
        try {
            assertTrue(server.getSessions()
                    .containsKey(networkId));
            server.setAllowedDevices(List.of("Summit"));
            assertFalse(server.getSessions()
                    .containsKey(networkId));
        } finally {
            server.stop();
        }
    }
}
