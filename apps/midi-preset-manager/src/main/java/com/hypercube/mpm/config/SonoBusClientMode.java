package com.hypercube.mpm.config;

/**
 * How the client uses SonoBus for the remote session audio.
 * <p>{@link #STANDALONE} launches the SonoBus application with the generated setup file.
 * {@link #VST} leaves the audio to the SonoBus plug-in running in the user's DAW: MPM only
 * connects the remote MIDI session and shows the connection details to paste in the plug-in.</p>
 */
public enum SonoBusClientMode {
    STANDALONE,
    VST;

    /**
     * Human-readable label shown in the client settings dialog.
     */
    public String label() {
        return switch (this) {
            case STANDALONE -> "Standalone (MPM launches SonoBus)";
            case VST -> "VST (SonoBus plugin in my DAW)";
        };
    }
}
