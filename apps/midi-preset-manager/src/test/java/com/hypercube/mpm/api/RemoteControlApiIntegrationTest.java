package com.hypercube.mpm.api;

import com.hypercube.mpm.api.generated.model.ServerStatus;
import com.hypercube.mpm.app.RemoteAccessService;
import com.hypercube.mpm.config.RemoteAccessSettings;
import com.hypercube.mpm.config.RemoteAccessSettingsService;
import com.hypercube.mpm.config.ServerSettings;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class RemoteControlApiIntegrationTest {
    @Test
    void servesTheOpenApiContractUnderApiV1() throws Exception {
        RemoteAccessSettings settings = new RemoteAccessSettings();
        RemoteAccessSettingsService settingsService = mock(RemoteAccessSettingsService.class);
        when(settingsService.getSettings()).thenReturn(settings);
        RemoteAccessService remoteAccessService = mock(RemoteAccessService.class);
        ServerStatus status = new ServerStatus();
        status.setRunning(false);
        status.setPort(10192);
        status.setApiPort(10193);
        status.setAuthenticationEnabled(false);
        status.setSessionName("mpm");
        var sonoBus = new com.hypercube.mpm.api.generated.model.SonoBusStatus();
        sonoBus.setEnabled(true);
        sonoBus.setRunning(false);
        sonoBus.setUdpPort(55207);
        sonoBus.setHeadless(true);
        sonoBus.setSessionName("mpm");
        sonoBus.setServer("aoo.sonobus.net:10998");
        status.setSonoBus(sonoBus);
        when(remoteAccessService.getStatus()).thenReturn(status);
        when(remoteAccessService.startScoped(any(ServerSettings.class), any())).thenReturn(status);

        try (AnnotationConfigApplicationContext parent = new AnnotationConfigApplicationContext()) {
            parent.registerBean(RemoteAccessService.class, () -> remoteAccessService);
            parent.registerBean(RemoteAccessSettingsService.class, () -> settingsService);
            parent.refresh();
            RemoteControlApiService api = new RemoteControlApiService(settingsService, parent);
            // Null bind address binds all interfaces, like the application does.
            int port = api.start(0, null);
            try {
                HttpClient client = HttpClient.newHttpClient();
                HttpResponse<String> response = client.send(
                        HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + "/api/v1/server"))
                                .GET()
                                .build(),
                        HttpResponse.BodyHandlers.ofString());
                assertEquals(200, response.statusCode(), response.body());
                assertTrue(response.body()
                        .contains("\"sessionName\":\"mpm\""), response.body());

                HttpResponse<String> start = client.send(
                        HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + "/api/v1/server/start"))
                                .header("Content-Type", "application/json")
                                .POST(HttpRequest.BodyPublishers.ofString("""
                                        {"mpmPort":10192,"password":"newpass","sessionName":"session-1","grantedSynths":["Mininova"]}
                                        """))
                                .build(),
                        HttpResponse.BodyHandlers.ofString());
                assertEquals(200, start.statusCode(), start.body());
                var captor = org.mockito.ArgumentCaptor.forClass(ServerSettings.class);
                verify(remoteAccessService).startScoped(captor.capture(), eq(List.of("Mininova")));
                assertEquals("newpass", captor.getValue()
                        .getPassword());
                assertEquals("session-1", captor.getValue()
                        .getSessionName());

                HttpResponse<String> invalidStart = client.send(
                        HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + "/api/v1/server/start"))
                                .header("Content-Type", "application/json")
                                .POST(HttpRequest.BodyPublishers.ofString("""
                                        {"password":"newpass","sessionName":"session-1"}
                                        """))
                                .build(),
                        HttpResponse.BodyHandlers.ofString());
                assertEquals(400, invalidStart.statusCode(), invalidStart.body());

                HttpResponse<String> emptyGranted = client.send(
                        HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + "/api/v1/server/start"))
                                .header("Content-Type", "application/json")
                                .POST(HttpRequest.BodyPublishers.ofString("""
                                        {"password":"newpass","sessionName":"session-1","grantedSynths":[]}
                                        """))
                                .build(),
                        HttpResponse.BodyHandlers.ofString());
                assertEquals(400, emptyGranted.statusCode(), emptyGranted.body());

                HttpResponse<String> passwordEndpoint = client.send(
                        HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + "/api/v1/server/password"))
                                .header("Content-Type", "application/json")
                                .PUT(HttpRequest.BodyPublishers.ofString("""
                                        {"password":"newpass"}
                                        """))
                                .build(),
                        HttpResponse.BodyHandlers.ofString());
                assertEquals(404, passwordEndpoint.statusCode(), passwordEndpoint.body());
            } finally {
                api.stop();
            }
        }
    }
}
