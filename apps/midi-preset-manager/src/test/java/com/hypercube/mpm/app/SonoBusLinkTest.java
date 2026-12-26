package com.hypercube.mpm.app;

import com.hypercube.mpm.config.ClientSettings;
import com.hypercube.workshop.midiworkshop.api.ports.remote.msg.SonoBusMode;
import org.junit.jupiter.api.Test;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SonoBusLinkTest {
    @Test
    void buildsAShareLinkWithTheAdvertisedServer() {
        ClientSettings settings = new ClientSettings();
        settings.setSonoBusConnectionMode(SonoBusMode.DIRECT);
        settings.setSonoBusServerOverride("phonic-garden.example.com:10999");
        settings.setSessionName("phonic-garden");
        settings.setPassword("secret");

        String link = SonoBusLink.build(settings);

        assertTrue(link.startsWith("http://go.sonobus.net/sblaunch?"));
        assertFalse(link.contains("phonic-garden.example.com"));
        assertFalse(link.contains("phonic-garden"));
        assertFalse(link.contains("secret"));
        Map<String, String> params = decodeParameters(link);
        assertEquals("phonic-garden.example.com:10999", params.get("s"));
        assertEquals("phonic-garden", params.get("g"));
        assertEquals("secret", params.get("p"));
    }

    @Test
    void fullyEncodesTheServerAndOmitsAnEmptyPassword() {
        ClientSettings settings = new ClientSettings();
        settings.setSonoBusConnectionMode(SonoBusMode.DIRECT);
        settings.setSonoBusServerOverride("phonic.example.com:10999");
        settings.setSessionName("my group&x");
        settings.setPassword("p@ss word+1");

        String link = SonoBusLink.build(settings);

        assertFalse(link.contains("phonic.example.com"));
        assertFalse(link.contains("10999"));
        assertFalse(link.contains("my group"));
        Map<String, String> params = decodeParameters(link);
        assertEquals("phonic.example.com:10999", params.get("s"));
        assertEquals("my group&x", params.get("g"));
        assertEquals("p@ss word+1", params.get("p"));

        settings.setPassword("");
        String withoutPassword = SonoBusLink.build(settings);
        assertFalse(decodeParameters(withoutPassword).containsKey("p"));
    }

    @Test
    void hidesTheIpAddressInTheServerParameter() {
        ClientSettings settings = new ClientSettings();
        settings.setSonoBusConnectionMode(SonoBusMode.DIRECT);
        settings.setSonoBusServerOverride("2.7.114.135:10999");
        settings.setSessionName("phonic-garden-session");
        settings.setPassword("test");

        String link = SonoBusLink.build(settings);

        assertFalse(link.contains("2.7.114.135"));
        assertTrue(link.contains("?s=%32%2E%37%2E%31%31%34%2E%31%33%35%3A%31%30%39%39%39&"));
        assertEquals("2.7.114.135:10999", decodeParameters(link).get("s"));
    }

    @Test
    void usesTheServerAdvertisedByTheMpmServer() {
        ClientSettings settings = new ClientSettings();
        settings.setMpmHost("internal.example");
        settings.setSonoBusConnectionMode(SonoBusMode.DIRECT);
        settings.setSonoBusServerOverride("203.0.113.42:10999");
        settings.setSessionName("session-1");

        String link = SonoBusLink.build(settings);

        assertFalse(link.contains("203.0.113.42"));
        assertEquals("203.0.113.42:10999", decodeParameters(link).get("s"));
        assertEquals("session-1", decodeParameters(link).get("g"));
    }

    private static Map<String, String> decodeParameters(String link) {
        Map<String, String> params = new LinkedHashMap<>();
        String query = link.substring(link.indexOf('?') + 1);
        for (String pair : query.split("&")) {
            int separator = pair.indexOf('=');
            String name = URLDecoder.decode(pair.substring(0, separator), StandardCharsets.UTF_8);
            String value = URLDecoder.decode(pair.substring(separator + 1), StandardCharsets.UTF_8);
            params.put(name, value);
        }
        return params;
    }
}
