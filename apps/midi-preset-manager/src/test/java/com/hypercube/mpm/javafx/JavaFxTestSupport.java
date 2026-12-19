package com.hypercube.mpm.javafx;

import javafx.application.Platform;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Shared bootstrap for headless JavaFX tests.
 */
public final class JavaFxTestSupport {
    private static boolean toolkitStarted;

    private JavaFxTestSupport() {
    }

    @FunctionalInterface
    public interface FxAction {
        void run() throws Exception;
    }

    public static synchronized void startToolkit() throws InterruptedException {
        if (toolkitStarted) {
            return;
        }
        CountDownLatch latch = new CountDownLatch(1);
        try {
            Platform.startup(() -> {
                // Closing the last test window must not shut the shared toolkit down.
                Platform.setImplicitExit(false);
                latch.countDown();
            });
        } catch (IllegalStateException alreadyStarted) {
            Platform.runLater(() -> {
                Platform.setImplicitExit(false);
                latch.countDown();
            });
        }
        assertTrue(latch.await(10, TimeUnit.SECONDS), "JavaFX toolkit did not start");
        toolkitStarted = true;
    }

    /**
     * Run an action on the JavaFX thread, propagate its failure to the JUnit thread and wait for
     * completion so the test never leaks asynchronous updates into the next test.
     */
    public static void runOnFxThread(FxAction action) throws Exception {
        CountDownLatch latch = new CountDownLatch(1);
        AtomicReference<Throwable> failure = new AtomicReference<>();
        Platform.runLater(() -> {
            try {
                action.run();
            } catch (Throwable t) {
                failure.set(t);
            } finally {
                latch.countDown();
            }
        });
        assertTrue(latch.await(10, TimeUnit.SECONDS), "JavaFX action timed out");
        Throwable error = failure.get();
        if (error == null) {
            return;
        }
        if (error instanceof Exception exception) {
            throw exception;
        }
        if (error instanceof Error err) {
            throw err;
        }
        throw new AssertionError(error);
    }
}
