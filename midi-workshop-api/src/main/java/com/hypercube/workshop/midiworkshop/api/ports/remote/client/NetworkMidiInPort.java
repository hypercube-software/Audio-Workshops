package com.hypercube.workshop.midiworkshop.api.ports.remote.client;

import com.hypercube.workshop.midiworkshop.api.CustomMidiEvent;
import com.hypercube.workshop.midiworkshop.api.listener.MidiListener;
import com.hypercube.workshop.midiworkshop.api.midi.firewall.MidiFirewall;
import com.hypercube.workshop.midiworkshop.api.midi.firewall.MidiFirewallRule;
import com.hypercube.workshop.midiworkshop.api.ports.local.in.MidiInPort;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;

import java.util.Optional;

@Slf4j
public class NetworkMidiInPort extends MidiInPort {
    private final String definition;
    private final NetworkMidiOutPort owner;
    /**
     * Optional firewall applied to messages received from the network.
     * <p>The server applies the authoritative firewall before sending anything to the hardware.
     * This one is a defense in depth for a client that relays events to another device.</p>
     */
    @Getter
    private volatile MidiFirewall firewall = MidiFirewall.INACTIVE;

    public NetworkMidiInPort(String definition, NetworkMidiOutPort owner) {
        super(definition);
        this.definition = definition;
        this.owner = owner;
    }

    public void setFirewall(MidiFirewall firewall) {
        this.firewall = firewall == null ? MidiFirewall.INACTIVE : firewall;
    }

    @Override
    public boolean isOpen() {
        return owner.isOpen();
    }

    @Override
    protected void effectiveOpen() throws Exception {
        // Parent NetworkMidiOutPort handles the connection
    }

    void onNewMidiEvent(CustomMidiEvent event) {
        Optional<MidiFirewallRule> blocked = firewall.match(event.getMessage()
                .getMessage());
        if (blocked.isPresent()) {
            log.warn("MIDI firewall blocked event '{}' from '{}' (rule: {})", event.getHexValuesSpaced(), getName(), blocked.get()
                    .getName());
            return;
        }
        for (MidiListener listener : listeners) {
            try {
                Thread.currentThread()
                        .setName("MIDI Listener for '%s'".formatted(getName()));
                listener.onEvent(this, event);
            } catch (RuntimeException e) {
                log.error("Unexpected error in midi listener", e);
            }
        }
    }
}
