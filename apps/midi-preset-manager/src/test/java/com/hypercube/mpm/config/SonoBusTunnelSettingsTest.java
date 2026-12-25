package com.hypercube.mpm.config;

import com.hypercube.mpm.app.SonoBusLink;
import com.hypercube.mpm.javafx.widgets.dialog.server.ServerSettingsModel;
import com.hypercube.workshop.midiworkshop.api.ports.remote.client.transport.RemoteTransportMode;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class SonoBusTunnelSettingsTest {
    @Test
    void serverTunnelUsesLocalEmbeddedConnectionServer() {
        ServerSettings settings = new ServerSettings();
        settings.setSonoBusServerMode(SonoBusServerMode.PRIVATE);
        settings.setTransport(RemoteTransportMode.WEBSOCKET);
        settings.setMpmHost("");

        assertThat(settings.isSonoBusTunnelEnabled()).isTrue();
        assertThat(settings.getSonoBusServer()).isEqualTo("127.0.0.1:10999");

        ServerSettings copy = settings.copy();
        assertThat(copy.getTransport()).isEqualTo(RemoteTransportMode.WEBSOCKET);
        assertThat(copy.isSonoBusTunnelEnabled()).isTrue();
    }

    @Test
    void serverDirectPrivateModeStillUsesMpmHost() {
        ServerSettings settings = new ServerSettings();
        settings.setSonoBusServerMode(SonoBusServerMode.PRIVATE);
        settings.setTransport(RemoteTransportMode.DIRECT);
        settings.setMpmHost("studio.example.com");

        assertThat(settings.isSonoBusTunnelEnabled()).isFalse();
        assertThat(settings.getSonoBusServer()).isEqualTo("studio.example.com:10999");
    }

    @Test
    void clientTunnelUsesLocalTunnelListenerForStandaloneAndVst() {
        ClientSettings settings = new ClientSettings();
        settings.setMpmHost("mpm.phonic-garden.com");
        settings.setTransport(RemoteTransportMode.WEBSOCKET);
        settings.setSonoBusServerMode(SonoBusServerMode.PRIVATE);
        settings.setSessionName("phonic-garden");
        settings.setPassword("secret");

        assertThat(settings.isSonoBusTunnelEnabled()).isTrue();
        assertThat(settings.getSonoBusServer()).isEqualTo("127.0.0.1:12000");
        assertThat(settings.resolveSonoBusServer()).isEqualTo("127.0.0.1:12000");
        // The client SonoBus UDP port must not collide with the default server SonoBus UDP port
        // (10194) on the server loopback, otherwise the server sends chat/audio to itself.
        assertThat(settings.getSonoBusUdpPort()).isEqualTo(12033);
        ServerSettings server = new ServerSettings();
        server.setMpmPort(10192);
        assertThat(server.getSonoBusUdpPort()).isEqualTo(10194);
        assertThat(settings.getSonoBusUdpPort()).isNotEqualTo(server.getSonoBusUdpPort());
        assertThat(java.net.URLDecoder.decode(SonoBusLink.build(settings), java.nio.charset.StandardCharsets.UTF_8))
                .contains("s=127.0.0.1:12000&g=phonic-garden&p=secret");

        settings.setSonoBusTunnelLocalPort(12500);
        assertThat(settings.getSonoBusServer()).isEqualTo("127.0.0.1:12500");

        ClientSettings copy = settings.copy();
        assertThat(copy.getSonoBusTunnelLocalPort()).isEqualTo(12500);
        assertThat(copy.getSonoBusTunnelPeerPort()).isEqualTo(12001);
        assertThat(copy.getSonoBusTunnelMaxPeerPorts()).isEqualTo(32);
    }

    @Test
    void clientDirectPrivateModeIgnoresTunnelListener() {
        ClientSettings settings = new ClientSettings();
        settings.setMpmHost("studio.example.com");
        settings.setTransport(RemoteTransportMode.DIRECT);
        settings.setSonoBusServerMode(SonoBusServerMode.PRIVATE);

        assertThat(settings.isSonoBusTunnelEnabled()).isFalse();
        assertThat(settings.getSonoBusServer()).isEqualTo("studio.example.com:10999");
    }

    @Test
    void serverSettingsDialogAllowsEmptyHostInWebSocketTunnelMode() {
        ServerSettingsModel model = ServerSettingsModel.fromSettings(new ServerSettings());
        model.updateFromDraft("", "10192", "secret", "session-1", true, false, "MPM", "",
                SonoBusServerMode.PRIVATE, "", RemoteTransportMode.WEBSOCKET);

        assertThat(model.isInvalid()).isFalse();
        assertThat(model.isWebSocketMode()).isTrue();
        assertThat(model.getSonoBusServer()).isEqualTo("127.0.0.1:10999");
        Optional<ServerSettings> settings = model.toSettings(null);
        assertThat(settings).isPresent();
        assertThat(settings.get()
                .getTransport()).isEqualTo(RemoteTransportMode.WEBSOCKET);
        assertThat(settings.get()
                .isSonoBusTunnelEnabled()).isTrue();
    }

    @Test
    void serverSettingsDialogStillRequiresHostInDirectPrivateMode() {
        ServerSettingsModel model = ServerSettingsModel.fromSettings(new ServerSettings());
        model.updateFromDraft("", "10192", "secret", "session-1", true, false, "MPM", "",
                SonoBusServerMode.PRIVATE, "", RemoteTransportMode.DIRECT);

        assertThat(model.isInvalid()).isTrue();
        assertThat(model.getErrorMessage()).contains("MPM server host is required");
    }
}
