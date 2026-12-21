package com.hypercube.mpm.app;

import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WindowsMidiCacheTest {
    @Test
    void parsesTheWindowsBuildNumberFromTheRegistryOutput() {
        String output = """
                HKEY_LOCAL_MACHINE\\SOFTWARE\\Microsoft\\Windows NT\\CurrentVersion
                    CurrentBuildNumber    REG_SZ    19045
                """;

        assertEquals(Optional.of(19045), WindowsMidiCache.parseBuildNumber(output));
    }

    @Test
    void returnsEmptyWhenTheBuildNumberIsMissing() {
        assertTrue(WindowsMidiCache.parseBuildNumber("unexpected").isEmpty());
    }
}
