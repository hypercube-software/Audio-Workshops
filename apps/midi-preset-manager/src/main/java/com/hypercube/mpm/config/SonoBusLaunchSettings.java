package com.hypercube.mpm.config;

import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Getter;
import lombok.Setter;

/**
 * Common SonoBus launch settings shared by the server and the client configuration sections.
 * <p>The SonoBus UDP port and the connection server are derived from the MPM server port and
 * host: the user only specifies the MPM port (and the MPM host on the client side).</p>
 */
@Getter
@Setter
public abstract class SonoBusLaunchSettings {
    public static final String PUBLIC_SONOBUS_SERVER = "aoo.sonobus.net:10998";
    public static final String PRIVATE_LOCAL_SONOBUS_SERVER = "127.0.0.1:10999";
    public static final int PRIVATE_SONOBUS_PORT = 10999;

    /**
     * Session password passed to SonoBus for the group.
     */
    private String password = "";
    /**
     * SonoBus group name.
     */
    private String sessionName = "";
    /**
     * SonoBus connection server mode: public official server or private embedded server.
     */
    private SonoBusServerMode sonoBusServerMode = SonoBusServerMode.PUBLIC;
    /**
     * True when SonoBus runs without its window.
     */
    private boolean sonoBusHeadless = true;
    /**
     * Displayed SonoBus user name.
     */
    private String sonoBusUsername = "MPM";
    /**
     * Optional explicit path to the SonoBus executable. Leave empty to auto-detect it.
     */
    private String sonoBusExecutable = "";
    /**
     * Optional SonoBus setup file (ASIO driver and stereo ports) used as the base of the
     * generated setup. When empty, MPM reuses the mode-specific setup in {@code networking/},
     * the user's SonoBus settings, or its built-in default setup.
     */
    private String sonoBusSetupFile = "";

    /**
     * @return true for the client configuration, false for the server configuration
     */
    @JsonIgnore
    public abstract boolean isClientMode();

    /**
     * @return TCP and UDP port of the MPM MIDI network server
     */
    public abstract int getMpmPort();

    /**
     * @return SonoBus connection server, {@code host:port}, derived from the mode
     */
    @JsonIgnore
    public abstract String getSonoBusServer();

    /**
     * The SonoBus UDP port is always the MPM server port plus two.
     */
    @JsonIgnore
    public int getSonoBusUdpPort() {
        return getMpmPort() + 2;
    }

    protected void copySonoBusFieldsTo(SonoBusLaunchSettings target) {
        target.password = password;
        target.sessionName = sessionName;
        target.sonoBusServerMode = sonoBusServerMode;
        target.sonoBusHeadless = sonoBusHeadless;
        target.sonoBusUsername = sonoBusUsername;
        target.sonoBusExecutable = sonoBusExecutable;
        target.sonoBusSetupFile = sonoBusSetupFile;
    }

    protected static String formatServer(String host, int port) {
        String trimmed = host == null ? "" : host.trim();
        return trimmed.isEmpty() ? "" : trimmed + ":" + port;
    }
}
