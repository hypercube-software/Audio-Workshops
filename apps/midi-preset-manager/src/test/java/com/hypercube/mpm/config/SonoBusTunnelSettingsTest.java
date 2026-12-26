package com.hypercube.mpm.config;

import com.hypercube.mpm.app.SonoBusLink;
import com.hypercube.mpm.javafx.widgets.dialog.server.ServerSettingsModel;
import com.hypercube.workshop.midiworkshop.api.ports.remote.client.transport.RemoteTransportMode;
import com.hypercube.workshop.midiworkshop.api.ports.remote.msg.SonoBusMode;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class SonoBusTunnelSettingsTest {
    @Test
    void serverWebModeUsesLocalEmbeddedConnectionServer() {
        ServerSettings settings = new ServerSettings();
        settings.setMode(ServerAccessMode.WEB);
        settings.setMpmHost("");

        assertThat(settings.getMode()).isEqualTo(ServerAccessMode.WEB);
        assertThat(settings.isSonoBusTunnelEnabled()).isTrue();
        assertThat(settings.getSonoBusServer()).isEqualTo("127.0.0.1:10999");

        ServerSettings copy = settings.copy();
        assertThat(copy.getMode()).isEqualTo(ServerAccessMode.WEB);
        assertThat(copy.isSonoBusTunnelEnabled()).isTrue();
    }

    @Test
    void serverDirectAndWebDirectModesUseMpmHost() {
        ServerSettings settings = new ServerSettings();
        settings.setMode(ServerAccessMode.DIRECT);
        settings.setMpmHost("studio.example.com");

        assertThat(settings.isSonoBusTunnelEnabled()).isFalse();
        assertThat(settings.getSonoBusServer()).isEqualTo("studio.example.com:10999");

        settings.setMode(ServerAccessMode.WEB_DIRECT);
        assertThat(settings.isSonoBusTunnelEnabled()).isFalse();
        assertThat(settings.getSonoBusServer()).isEqualTo("studio.example.com:10999");
    }

    @Test
    void clientTunnelUsesLocalTunnelListenerForStandaloneAndVst() {
        ClientSettings settings = new ClientSettings();
        settings.setMpmHost("mpm.phonic-garden.com");
        settings.setTransport(RemoteTransportMode.WEB);
        settings.setSonoBusConnectionMode(SonoBusMode.TUNNEL);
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
        assertThat(copy.getSonoBusConnectionMode()).isEqualTo(SonoBusMode.TUNNEL);
    }

    @Test
    void clientDirectModeUsesTheServerAdvertisedEndpoint() {
        ClientSettings settings = new ClientSettings();
        settings.setMpmHost("studio.example.com");
        settings.setTransport(RemoteTransportMode.WEB);
        settings.setSonoBusConnectionMode(SonoBusMode.DIRECT);
        settings.setSonoBusServerOverride("203.0.113.42:10999");

        assertThat(settings.isSonoBusTunnelEnabled()).isFalse();
        assertThat(settings.getSonoBusServer()).isEqualTo("203.0.113.42:10999");
        assertThat(settings.getSonoBusUdpPort()).isEqualTo(10194);
    }

    @Test
    void serverSettingsDialogAllowsEmptyHostInWebMode() {
        ServerSettingsModel model = ServerSettingsModel.fromSettings(new ServerSettings());
        model.updateFromDraft("", "10192", "secret", "session-1", true, false, "MPM", "", "",
                ServerAccessMode.WEB);

        assertThat(model.isInvalid()).isFalse();
        assertThat(model.isSonoBusTunnel()).isTrue();
        assertThat(model.getSonoBusServer()).isEqualTo("127.0.0.1:10999");
        Optional<ServerSettings> settings = model.toSettings(null);
        assertThat(settings).isPresent();
        assertThat(settings.get()
                .getMode()).isEqualTo(ServerAccessMode.WEB);
        assertThat(settings.get()
                .isSonoBusTunnelEnabled()).isTrue();
    }

    @Test
    void serverSettingsDialogRequiresHostInDirectModeOnly() {
        ServerSettingsModel model = ServerSettingsModel.fromSettings(new ServerSettings());
        model.updateFromDraft("", "10192", "secret", "session-1", true, false, "MPM", "", "",
                ServerAccessMode.DIRECT);

        assertThat(model.isInvalid()).isTrue();
        assertThat(model.getErrorMessage()).contains("MPM server host is required");

        model.updateFromDraft("", "10192", "secret", "session-1", true, false, "MPM", "", "",
                ServerAccessMode.WEB_DIRECT);
        assertThat(model.isInvalid()).isFalse();
        assertThat(model.getSonoBusServer()).isEqualTo("public IPv4 (automatic):10999");
    }
}
