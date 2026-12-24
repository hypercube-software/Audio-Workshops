package com.hypercube.mpm.app;

import com.hypercube.mpm.config.ServerSettings;
import com.hypercube.mpm.config.SonoBusServerMode;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PublicIpResolverTest {
    @Test
    void explicitPublicHostWinsOverAutomaticDetection() {
        PublicIpResolver resolver = new PublicIpResolver() {
            @Override
            String fetchPublicIpv4() {
                throw new AssertionError("automatic detection must not run when an override is configured");
            }
        };
        ServerSettings settings = new ServerSettings();
        settings.setSonoBusServerMode(SonoBusServerMode.PRIVATE);
        settings.setSonoBusPublicHost("synth.example.org");

        assertEquals(Optional.of("synth.example.org:10999"), resolver.resolveEndpoint(settings));
    }

    @Test
    void explicitHostMayCarryItsOwnPort() {
        PublicIpResolver resolver = new PublicIpResolver();
        ServerSettings settings = new ServerSettings();
        settings.setSonoBusServerMode(SonoBusServerMode.PRIVATE);
        settings.setSonoBusPublicHost("203.0.113.42:12000");

        assertEquals(Optional.of("203.0.113.42:12000"), resolver.resolveEndpoint(settings));
    }

    @Test
    void automaticDetectionIsNotUsedForPublicServerOrDisabledSonoBus() {
        PublicIpResolver resolver = new PublicIpResolver() {
            @Override
            String fetchPublicIpv4() {
                throw new AssertionError("automatic detection must not run");
            }
        };
        ServerSettings settings = new ServerSettings();
        settings.setSonoBusServerMode(SonoBusServerMode.PUBLIC);
        assertTrue(resolver.resolveEndpoint(settings)
                .isEmpty());

        settings.setSonoBusServerMode(SonoBusServerMode.PRIVATE);
        settings.setLaunchSonoBus(false);
        assertTrue(resolver.resolveEndpoint(settings)
                .isEmpty());
    }

    @Test
    void detectedPublicIpv4IsUsedAndCached() {
        int[] calls = {0};
        PublicIpResolver resolver = new PublicIpResolver() {
            @Override
            String fetchPublicIpv4() {
                calls[0]++;
                return "8.8.8.8";
            }
        };
        ServerSettings settings = new ServerSettings();
        settings.setSonoBusServerMode(SonoBusServerMode.PRIVATE);

        assertEquals(Optional.of("8.8.8.8:10999"), resolver.resolveEndpoint(settings));
        assertEquals(Optional.of("8.8.8.8:10999"), resolver.resolveEndpoint(settings));
        assertEquals(1, calls[0]);
    }

    @Test
    void validatesPublicIpv4Addresses() {
        assertFalse(PublicIpResolver.isPublicIpv4("203.0.113.42")); // documentation range rejected
        assertTrue(PublicIpResolver.isPublicIpv4("8.8.8.8"));
        assertFalse(PublicIpResolver.isPublicIpv4("198.51.100.10"));
        assertFalse(PublicIpResolver.isPublicIpv4("192.168.1.30"));
        assertFalse(PublicIpResolver.isPublicIpv4("10.0.0.1"));
        assertFalse(PublicIpResolver.isPublicIpv4("172.20.1.1"));
        assertFalse(PublicIpResolver.isPublicIpv4("169.254.104.240"));
        assertFalse(PublicIpResolver.isPublicIpv4("100.64.0.1"));
        assertFalse(PublicIpResolver.isPublicIpv4("127.0.0.1"));
        assertFalse(PublicIpResolver.isPublicIpv4("not-an-ip"));
        assertFalse(PublicIpResolver.isPublicIpv4("2001:db8::1"));
    }
}
