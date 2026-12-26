package com.hypercube.workshop.midiworkshop.api.ports.remote.server;

import com.hypercube.workshop.midiworkshop.api.MidiPortsManager;
import com.hypercube.workshop.midiworkshop.api.ports.remote.msg.NetWorkMessageOrigin;
import com.hypercube.workshop.midiworkshop.api.ports.remote.msg.NetworkMessage;
import com.hypercube.workshop.midiworkshop.api.ports.remote.msg.QuerySessionNetworkMessage;
import com.hypercube.workshop.midiworkshop.api.ports.remote.msg.SessionConfigNetworkMessage;
import com.hypercube.workshop.midiworkshop.api.ports.remote.msg.SessionConfigStatus;
import com.hypercube.workshop.midiworkshop.api.ports.remote.msg.SonoBusMode;
import com.hypercube.workshop.midiworkshop.api.sysex.library.MidiDeviceLibrary;
import com.hypercube.workshop.midiworkshop.api.sysex.library.device.MidiDeviceDefinition;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.Socket;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class NetworkServerSessionQueryTest {
    private NetworkServer server;

    @BeforeEach
    void setUp() {
        MidiDeviceLibrary library = mock(MidiDeviceLibrary.class);
        Map<String, MidiDeviceDefinition> devices = new LinkedHashMap<>();
        devices.put("Mininova", device("Mininova"));
        devices.put("Summit", device("Summit"));
        when(library.getDevices()).thenReturn(devices);
        server = new NetworkServer(new NetworkServerConfig(library, mock(MidiPortsManager.class)), "secret");
        server.setSessionName("phonic-garden");
    }

    @AfterEach
    void tearDown() {
        if (server != null) {
            server.stop();
        }
    }

    private MidiDeviceDefinition device(String name) {
        MidiDeviceDefinition device = new MidiDeviceDefinition();
        device.setDeviceName(name);
        return device;
    }

    private SessionConfigNetworkMessage query(String password, String sessionName) throws IOException {
        try (Socket socket = new Socket("127.0.0.1", server.getPort())) {
            OutputStream out = socket.getOutputStream();
            new QuerySessionNetworkMessage(NetWorkMessageOrigin.TCP, password, sessionName).serialize(out);
            out.flush();
            InputStream in = socket.getInputStream();
            NetworkMessage response = NetworkMessage.deserialize(NetWorkMessageOrigin.TCP, in);
            return (SessionConfigNetworkMessage) response;
        }
    }

    @Test
    void returnsEveryLibraryDeviceForAnAllSession() throws IOException {
        server.setAllowedDevices(null);
        server.start(0);

        SessionConfigNetworkMessage response = query("secret", "phonic-garden");

        assertTrue(response.isOk());
        assertEquals("phonic-garden", response.getSessionName());
        assertEquals(List.of("Mininova", "Summit"), response.getDevices());
    }

    @Test
    void returnsOnlyGrantedDevicesForAScopedSession() throws IOException {
        server.setAllowedDevices(List.of("Summit"));
        server.start(0);

        SessionConfigNetworkMessage response = query("secret", "phonic-garden");

        assertTrue(response.isOk());
        assertEquals(List.of("Summit"), response.getDevices());
    }

    @Test
    void rejectsAWrongPassword() throws IOException {
        server.start(0);

        SessionConfigNetworkMessage response = query("wrong", "phonic-garden");

        assertFalse(response.isOk());
        assertEquals(SessionConfigStatus.AUTHENTICATION_FAILED, response.getStatus());
        assertTrue(response.getDevices()
                .isEmpty());
    }

    @Test
    void rejectsAnUnknownSessionName() throws IOException {
        server.start(0);

        SessionConfigNetworkMessage response = query("secret", "another-session");

        assertFalse(response.isOk());
        assertEquals(SessionConfigStatus.SESSION_MISMATCH, response.getStatus());
        assertTrue(response.getDevices()
                .isEmpty());
    }

    @Test
    void sendsTheConfiguredSonoBusEndpointAndModeToGrantedClients() throws IOException {
        server.setSonoBusPublicServer("203.0.113.42:10999");
        server.setSonoBusMode(SonoBusMode.DIRECT);
        server.start(0);

        SessionConfigNetworkMessage response = query("secret", "phonic-garden");

        assertTrue(response.isOk());
        assertEquals("203.0.113.42:10999", response.getSonoBusServer());
        assertEquals(SonoBusMode.DIRECT, response.getSonoBusMode());
    }

    @Test
    void sendsTunnelModeToGrantedClients() throws IOException {
        server.setSonoBusMode(SonoBusMode.TUNNEL);
        server.start(0);

        SessionConfigNetworkMessage response = query("secret", "phonic-garden");

        assertTrue(response.isOk());
        assertEquals("", response.getSonoBusServer());
        assertEquals(SonoBusMode.TUNNEL, response.getSonoBusMode());
    }

    @Test
    void reportsWhenNoSessionNameIsConfigured() throws IOException {
        server.setSessionName(null);
        server.start(0);

        SessionConfigNetworkMessage response = query("secret", "phonic-garden");

        assertFalse(response.isOk());
        assertEquals(SessionConfigStatus.SESSION_NOT_ACTIVE, response.getStatus());
    }
}
