package com.hypercube.mpm.javafx.bootstrap;

import lombok.experimental.UtilityClass;
import lombok.extern.slf4j.Slf4j;

import java.lang.management.ManagementFactory;

/**
 * Log the elapsed time of the startup milestones, from the start of the JVM.
 * <p>The marks appear in the application log, so a slow launch can be diagnosed from the log file
 * of the user instead of guessing. They stay cheap: one line per milestone.</p>
 */
@Slf4j
@UtilityClass
public class StartupLog {
    private static final long JVM_START_MS = ManagementFactory.getRuntimeMXBean()
            .getStartTime();

    /**
     * @return the milliseconds elapsed since the start of the JVM
     */
    public static long elapsedMs() {
        return System.currentTimeMillis() - JVM_START_MS;
    }

    /**
     * Log a startup milestone with the elapsed time since the start of the JVM.
     *
     * @param step the milestone, in a few words
     */
    public static void mark(String step) {
        log.info("Startup: {} ({} ms)", step, elapsedMs());
    }
}
