package com.hypercube.mpm.app;

import com.hypercube.mpm.config.ClientSettings;

import java.nio.charset.StandardCharsets;

/**
 * Build the SonoBus share link that fills the Connect page of the SonoBus application or VST
 * plug-in (its Paste button recognizes {@code go.sonobus.net/sblaunch} links).
 * <p>The link carries the connection server ({@code s}), the group name ({@code g}) and, when
 * set, the group password ({@code p}). The user name is not part of the format.</p>
 * <p>Every byte of the parameter values is percent-encoded: SonoBus decodes standard
 * {@code %XX} escapes, so the link still fills the Connect page while the server address,
 * group and password do not appear in clear in the URL.</p>
 */
public final class SonoBusLink {
    private static final String LAUNCH_URL = "http://go.sonobus.net/sblaunch";
    private static final char[] HEX = "0123456789ABCDEF".toCharArray();

    private SonoBusLink() {
    }

    public static String build(ClientSettings settings) {
        if (settings == null) {
            return "";
        }
        String server = settings.resolveSonoBusServer();
        String group = settings.getSessionName();
        String password = settings.getPassword();
        StringBuilder link = new StringBuilder(LAUNCH_URL)
                .append("?s=")
                .append(encode(server))
                .append("&g=")
                .append(encode(group));
        if (password != null && !password.isEmpty()) {
            link.append("&p=")
                    .append(encode(password));
        }
        return link.toString();
    }

    private static String encode(String value) {
        if (value == null) {
            return "";
        }
        byte[] bytes = value.trim()
                .getBytes(StandardCharsets.UTF_8);
        StringBuilder encoded = new StringBuilder(bytes.length * 3);
        for (byte b : bytes) {
            int unsigned = b & 0xFF;
            encoded.append('%')
                    .append(HEX[unsigned >> 4])
                    .append(HEX[unsigned & 0x0F]);
        }
        return encoded.toString();
    }
}
