package com.hypercube.mpm.config;

import lombok.Getter;
import lombok.Setter;

/**
 * Common SonoBus launch settings shared by the server and the client configuration sections.
 */
@Getter
@Setter
public abstract class SonoBusLaunchSettings {
    /**
     * Session password passed to SonoBus for the group.
     */
    private String password = "";
    /**
     * SonoBus group name.
     */
    private String sessionName = "";
    /**
     * SonoBus connection server, {@code host:port}.
     */
    private String sonoBusServer = "aoo.sonobus.net:10998";
    /**
     * True when SonoBus runs without its window.
     */
    private boolean sonoBusHeadless = true;
    /**
     * UDP port used by SonoBus for audio.
     */
    private int sonoBusUdpPort = 55207;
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
    public abstract boolean isClientMode();

    protected void copySonoBusFieldsTo(SonoBusLaunchSettings target) {
        target.password = password;
        target.sessionName = sessionName;
        target.sonoBusServer = sonoBusServer;
        target.sonoBusHeadless = sonoBusHeadless;
        target.sonoBusUdpPort = sonoBusUdpPort;
        target.sonoBusUsername = sonoBusUsername;
        target.sonoBusExecutable = sonoBusExecutable;
        target.sonoBusSetupFile = sonoBusSetupFile;
    }
}
