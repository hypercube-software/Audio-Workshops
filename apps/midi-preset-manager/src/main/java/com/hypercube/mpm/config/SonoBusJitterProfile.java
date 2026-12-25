package com.hypercube.mpm.config;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Client-side SonoBus receive jitter buffer profile. The jitter buffer is a receive buffer: in
 * the MPM remote synthesizer scenario the client receives the server audio (the server never
 * receives audio from the client), so the profile applies to the client SonoBus receive buffer.
 * <p>Manual profiles use a fixed buffer size (SonoBus {@code defnetauto=0}); auto profiles let
 * SonoBus adjust the buffer itself ({@code defnetauto=1} for Auto, {@code 2} for Auto Increased),
 * starting from the profile buffer time.</p>
 */
@Getter
@RequiredArgsConstructor
public enum SonoBusJitterProfile {
    /**
     * Low latency for live playing; occasional dropouts are accepted.
     */
    LIVE(20, 0),
    /**
     * Higher latency for recording/sending a sequence; the jitter buffer absorbs network bursts
     * to avoid dropouts.
     */
    RECORDING(150, 0),
    /**
     * SonoBus automatic jitter buffer adjustment (can grow and shrink).
     */
    AUTO(20, 2),
    /**
     * SonoBus automatic jitter buffer increase only (grows when dropouts are detected and never
     * decreases again).
     */
    AUTO_PLUS(20, 1);

    private final int bufferMs;
    /**
     * SonoBus {@code defnetauto} value: 0 Off (manual), 1 Auto-Increase, 2 Auto-Full, 3 Initial-Auto.
     */
    private final int autoMode;

    public boolean isAutomatic() {
        return autoMode != 0;
    }

    /**
     * Human-readable label shown in the client settings dialog.
     */
    public String label() {
        return switch (this) {
            case LIVE -> "Live - manual, low latency (%d ms, dropouts possible)".formatted(bufferMs);
            case RECORDING -> "Recording - manual, no dropouts (%d ms)".formatted(bufferMs);
            case AUTO -> "Auto - automatic adjustment (starts at %d ms)".formatted(bufferMs);
            case AUTO_PLUS -> "Auto+ - auto increase only (starts at %d ms)".formatted(bufferMs);
        };
    }
}
