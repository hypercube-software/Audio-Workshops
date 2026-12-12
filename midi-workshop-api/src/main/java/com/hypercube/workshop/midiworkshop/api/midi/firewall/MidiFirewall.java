package com.hypercube.workshop.midiworkshop.api.midi.firewall;

import com.fasterxml.jackson.annotation.JsonCreator;
import lombok.Getter;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * A compiled list of deny rules.
 * <p>An empty firewall is inactive and its {@link #match(byte[])} method returns
 * {@link Optional#empty()} immediately. A device without a {@code firewall} section in its YAML
 * definition always gets {@link #INACTIVE}, so the feature costs nothing when it is not
 * configured.</p>
 */
public final class MidiFirewall {
    public static final MidiFirewall INACTIVE = new MidiFirewall(List.of());

    @Getter
    private final List<MidiFirewallRule> rules;

    @JsonCreator(mode = JsonCreator.Mode.DELEGATING)
    public MidiFirewall(List<MidiFirewallRule> rules) {
        this.rules = rules == null ? List.of() : List.copyOf(rules);
    }

    /**
     * @return true when at least one deny rule is configured
     */
    public boolean isEnabled() {
        return !rules.isEmpty();
    }

    /**
     * Find the first rule matching the frame.
     *
     * @return the matching rule, or {@link Optional#empty()} when the frame is allowed
     */
    public Optional<MidiFirewallRule> match(byte[] payload) {
        if (rules.isEmpty()) {
            return Optional.empty();
        }
        for (MidiFirewallRule rule : rules) {
            if (rule.matches(payload)) {
                return Optional.of(rule);
            }
        }
        return Optional.empty();
    }

    /**
     * Combine two firewalls. Used when a {@code -user.yml} file adds rules to a base device.
     */
    public static MidiFirewall merge(MidiFirewall base, MidiFirewall extra) {
        if (base == null || !base.isEnabled()) {
            return extra == null ? INACTIVE : extra;
        }
        if (extra == null || !extra.isEnabled()) {
            return base;
        }
        List<MidiFirewallRule> merged = new ArrayList<>(base.rules.size() + extra.rules.size());
        merged.addAll(base.rules);
        merged.addAll(extra.rules);
        return new MidiFirewall(merged);
    }
}
