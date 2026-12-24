package com.hypercube.mpm.app;

import com.hypercube.mpm.config.ServerSettings;
import com.hypercube.mpm.config.SonoBusLaunchSettings;
import com.hypercube.mpm.config.SonoBusServerMode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Optional;

/**
 * Resolves the direct SonoBus connection server endpoint advertised to MPM clients.
 * <p>The explicit {@code server.sonoBusPublicHost} setting wins (IP address or DDNS hostname).
 * Otherwise MPM detects its public IPv4 address through short-lived HTTPS calls and caches it
 * for a few minutes. Only an IPv4 address is used because SonoBus still relies primarily on
 * IPv4.</p>
 */
@Slf4j
@Component
public class PublicIpResolver {
    private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(2);
    private static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(3);
    private static final long CACHE_DURATION_MS = 5 * 60 * 1000L;
    private static final String IPIFY_URL = "https://api.ipify.org";
    private static final String CLOUDFLARE_TRACE_URL = "https://www.cloudflare.com/cdn-cgi/trace";

    private final HttpClient httpClient;
    private volatile String cachedIpv4;
    private volatile long cacheExpiresAt;

    public PublicIpResolver() {
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(CONNECT_TIMEOUT)
                .followRedirects(HttpClient.Redirect.NEVER)
                .build();
    }

    /**
     * Resolve the SonoBus connection server endpoint ({@code host:port}) for the given server
     * settings. Returns empty when SonoBus is disabled, uses the public AOO server, or when no
     * public endpoint can be determined.
     */
    public Optional<String> resolveEndpoint(ServerSettings settings) {
        if (settings == null || !settings.isLaunchSonoBus()
                || settings.getSonoBusServerMode() != SonoBusServerMode.PRIVATE) {
            return Optional.empty();
        }
        String override = settings.getSonoBusPublicHost() == null ? "" : settings.getSonoBusPublicHost()
                .trim();
        if (!override.isEmpty()) {
            return Optional.of(formatEndpoint(override));
        }
        return resolvePublicIpv4().map(this::formatEndpoint);
    }

    Optional<String> resolvePublicIpv4() {
        String cached = cachedIpv4;
        if (cached != null && System.currentTimeMillis() < cacheExpiresAt) {
            return Optional.of(cached);
        }
        String detected = fetchPublicIpv4();
        if (detected != null) {
            cachedIpv4 = detected;
            cacheExpiresAt = System.currentTimeMillis() + CACHE_DURATION_MS;
            return Optional.of(detected);
        }
        return Optional.empty();
    }

    /**
     * Overridable in tests to avoid real network calls.
     */
    String fetchPublicIpv4() {
        String ip = fetchPlainText(IPIFY_URL);
        if (isPublicIpv4(ip)) {
            return ip;
        }
        String trace = fetchPlainText(CLOUDFLARE_TRACE_URL);
        if (trace != null) {
            for (String line : trace.split("\\R")) {
                if (line.startsWith("ip=")) {
                    String traceIp = line.substring(3)
                            .trim();
                    if (isPublicIpv4(traceIp)) {
                        return traceIp;
                    }
                }
            }
        }
        log.warn("Unable to determine the public IPv4 address for SonoBus; configure server.sonoBusPublicHost or check the outbound HTTPS connection");
        return null;
    }

    private String fetchPlainText(String url) {
        try {
            HttpRequest request = HttpRequest.newBuilder(URI.create(url))
                    .timeout(REQUEST_TIMEOUT)
                    .header("Accept", "text/plain")
                    .GET()
                    .build();
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() == 200) {
                String body = response.body();
                return body == null ? null : body.trim();
            }
            log.debug("Public IP service {} returned HTTP {}", url, response.statusCode());
        } catch (InterruptedException e) {
            Thread.currentThread()
                    .interrupt();
        } catch (IOException | RuntimeException e) {
            log.debug("Unable to reach public IP service {}: {}", url, e.getMessage());
        }
        return null;
    }

    private String formatEndpoint(String host) {
        String trimmed = host.trim();
        int lastColon = trimmed.lastIndexOf(':');
        if (lastColon > 0 && trimmed.indexOf(':') == lastColon) {
            String portText = trimmed.substring(lastColon + 1);
            if (portText.matches("\\d+")) {
                int port = Integer.parseInt(portText);
                if (port >= 1 && port <= 65535) {
                    return trimmed;
                }
            }
        }
        return trimmed + ":" + SonoBusLaunchSettings.PRIVATE_SONOBUS_PORT;
    }

    static boolean isPublicIpv4(String value) {
        if (value == null) {
            return false;
        }
        String trimmed = value.trim();
        String[] parts = trimmed.split("\\.");
        if (parts.length != 4) {
            return false;
        }
        int[] octets = new int[4];
        for (int i = 0; i < 4; i++) {
            if (parts[i].isEmpty() || parts[i].length() > 3) {
                return false;
            }
            try {
                octets[i] = Integer.parseInt(parts[i]);
            } catch (NumberFormatException e) {
                return false;
            }
            if (octets[i] < 0 || octets[i] > 255) {
                return false;
            }
        }
        int first = octets[0];
        int second = octets[1];
        if (first == 0 || first == 10 || first == 127 || first >= 224) {
            return false;
        }
        if (first == 169 && second == 254) {
            return false;
        }
        if (first == 172 && second >= 16 && second <= 31) {
            return false;
        }
        if (first == 192 && second == 168) {
            return false;
        }
        if (first == 100 && second >= 64 && second <= 127) {
            return false;
        }
        if (first == 198 && (second == 18 || second == 19)) {
            return false;
        }
        if (first == 198 && second == 51 && octets[2] == 100) {
            return false;
        }
        if (first == 203 && second == 0 && octets[2] == 113) {
            return false;
        }
        if (first == 192 && second == 0 && octets[2] == 2) {
            return false;
        }
        return true;
    }
}
