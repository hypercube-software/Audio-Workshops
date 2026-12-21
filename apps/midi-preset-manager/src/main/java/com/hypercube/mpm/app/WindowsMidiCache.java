package com.hypercube.mpm.app;

import lombok.experimental.UtilityClass;
import lombok.extern.slf4j.Slf4j;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Optional;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Windows 10 (build 19045 and older) caches the WinMM MIDI device list per process.
 * A device plugged in after the application starts is therefore never seen by an in-process
 * rescan. Windows 11 builds from February 2026 onwards refresh the list correctly.
 */
@UtilityClass
@Slf4j
public class WindowsMidiCache {
    private static final int FIRST_WINDOWS_11_BUILD = 22000;
    private static final Pattern BUILD_NUMBER_PATTERN = Pattern.compile("CurrentBuildNumber\\s+REG_\\w+\\s+(\\d+)");

    /**
     * @return true when the current Windows version needs an application restart to see a MIDI
     * device plugged in after launch
     */
    public boolean requiresRestartForHotplug() {
        String osName = System.getProperty("os.name", "");
        String lowerOsName = osName.toLowerCase(Locale.ROOT);
        if (!lowerOsName.contains("windows")) {
            return false;
        }
        return windowsBuildNumber()
                .map(build -> build < FIRST_WINDOWS_11_BUILD)
                .orElseGet(() -> lowerOsName.contains("windows 10"));
    }

    Optional<Integer> windowsBuildNumber() {
        try {
            Process process = new ProcessBuilder("reg", "query", "HKLM\\SOFTWARE\\Microsoft\\Windows NT\\CurrentVersion", "/v", "CurrentBuildNumber")
                    .redirectErrorStream(true)
                    .start();
            String output = new String(process.getInputStream()
                    .readAllBytes(), StandardCharsets.UTF_8);
            if (!process.waitFor(2, TimeUnit.SECONDS)) {
                process.destroyForcibly();
            }
            return parseBuildNumber(output);
        } catch (IOException e) {
            log.debug("Unable to read the Windows build number", e);
            return Optional.empty();
        } catch (InterruptedException e) {
            Thread.currentThread()
                    .interrupt();
            return Optional.empty();
        }
    }

    Optional<Integer> parseBuildNumber(String regOutput) {
        if (regOutput == null) {
            return Optional.empty();
        }
        Matcher matcher = BUILD_NUMBER_PATTERN.matcher(regOutput);
        if (!matcher.find()) {
            return Optional.empty();
        }
        try {
            return Optional.of(Integer.parseInt(matcher.group(1)));
        } catch (NumberFormatException e) {
            return Optional.empty();
        }
    }
}
