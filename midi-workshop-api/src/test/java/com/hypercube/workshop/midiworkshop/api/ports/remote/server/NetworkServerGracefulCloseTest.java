package com.hypercube.workshop.midiworkshop.api.ports.remote.server;

import com.hypercube.workshop.midiworkshop.api.MidiPortsManager;
import com.hypercube.workshop.midiworkshop.api.ports.remote.msg.CloseSessionNetworkMessage;
import com.hypercube.workshop.midiworkshop.api.ports.remote.msg.NetWorkMessageOrigin;
import com.hypercube.workshop.midiworkshop.api.ports.remote.msg.NetworkMessage;
import com.hypercube.workshop.midiworkshop.api.ports.remote.msg.OpenSesssionNetworkMessage;
import com.hypercube.workshop.midiworkshop.api.sysex.library.MidiDeviceLibrary;
import com.hypercube.workshop.midiworkshop.api.sysex.library.device.MidiDeviceDefinition;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.Socket;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class NetworkServerGracefulCloseTest {
    @Test
    void stopSendsACloseSessionMessageToEveryActiveSession() throws Exception {
        MidiDeviceLibrary library = mock(MidiDeviceLibrary.class);
        MidiPortsManager portsManager = mock(MidiPortsManager.class);
        MidiDeviceDefinition device = new MidiDeviceDefinition();
        device.setDeviceName("Mininova");
        device.setInputMidiDevice("Mininova IN");
        long networkId = device.getDeviceNetworkId();
        when(library.getDevices()).thenReturn(Map.of("Mininova", device));
        when(library.getDeviceByNetworkId(networkId)).thenReturn(device);
        when(portsManager.getInput(anyString())).thenReturn(Optional.empty());

        NetworkServer server = new NetworkServer(new NetworkServerConfig(library, portsManager), "secret");
        server.start(0);
        try (Socket client = new Socket("127.0.0.1", server.getPort())) {
            client.setSoTimeout(3000);
            new OpenSesssionNetworkMessage(NetWorkMessageOrigin.TCP, networkId, "secret").serialize(client.getOutputStream());
            client.getOutputStream()
                    .flush();
            awaitSession(server, networkId);

            server.stop();

            // The server may have sent timing probe pings before the close message.
            NetworkMessage message = NetworkMessage.deserialize(NetWorkMessageOrigin.TCP, client.getInputStream());
            while (!(message instanceof CloseSessionNetworkMessage)) {
                message = NetworkMessage.deserialize(NetWorkMessageOrigin.TCP, client.getInputStream());
            }
            CloseSessionNetworkMessage close = assertInstanceOf(CloseSessionNetworkMessage.class, message);
            assertEquals(networkId, close.getNetworkId());
        } finally {
            server.stop();
        }
    }

    private static void awaitSession(NetworkServer server, long networkId) throws InterruptedException {
        long deadline = System.currentTimeMillis() + 3000;
        while (!server.getSessions()
                .containsKey(networkId) && System.currentTimeMillis() < deadline) {
            Thread.sleep(10);
        }
        assertTrue(server.getSessions()
                .containsKey(networkId), "the server should have opened the session");
    }
}
