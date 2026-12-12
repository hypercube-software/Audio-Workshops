package com.hypercube.workshop.midiworkshop.api.midi.firewall;

import com.hypercube.workshop.midiworkshop.api.errors.MidiConfigError;
import lombok.Getter;

/**
 * One deny rule of the MIDI firewall.
 * <p>The pattern is compiled when the device library is loaded, so matching a message never
 * allocates or parses anything.</p>
 */
@Getter
public final class MidiFirewallRule {
    /**
     * Human readable name used when a message is blocked. Defaults to the pattern itself.
     */
    private final String name;
    /**
     * Original textual pattern, kept for diagnostics.
     */
    private final String pattern;
    /**
     * Compiled matcher.
     */
    private final MidiFramePattern matcher;

    public MidiFirewallRule(String name, String pattern) {
        if (pattern == null || pattern.isBlank()) {
            throw new MidiConfigError("A MIDI firewall rule requires a pattern");
        }
        this.name = name == null || name.isBlank() ? pattern : name;
        this.pattern = pattern;
        this.matcher = MidiFramePattern.compile(pattern);
    }

    public boolean matches(byte[] payload) {
        return matcher.matches(payload);
    }

    @Override
    public String toString() {
        return name;
    }
}
