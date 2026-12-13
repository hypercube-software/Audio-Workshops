package com.hypercube.workshop.midiworkshop.sequencer;

import com.hypercube.workshop.midiworkshop.api.MidiPortsManager;
import com.hypercube.workshop.midiworkshop.api.clock.MidiClockType;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.shell.core.command.annotation.Command;
import org.springframework.shell.core.command.annotation.Option;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Component
@Slf4j
@AllArgsConstructor
public class MidiSequencerCLI {
    private final MidiSequencer sequencer;

    @Command(name = "reset", description = "Reset all MIDI out devices")
    public void reset() {
        MidiPortsManager m = new MidiPortsManager();
        m.collectHardwareDevices();
        m.getOutputs()
                .forEach(o -> {
                    log.info("Reset device " + o.getName());
                    o.open();
                    o.sendAllOff();
                    o.close();
                });
    }

    @Command(name = "elise", description = "Play something")
    public void elise(@Option(shortName = 'o') String outputDevice, @Option(shortName = 't') int tempo) throws IOException {
        MidiPortsManager m = new MidiPortsManager();
        m.collectHardwareDevices();
        m.listPorts();
        try (var out = m.openOutput(outputDevice)) {
            sequencer.playResource(out, "midi/for_elise_by_beethoven.mid", tempo);
        }
    }

    @Command(name = "bach", description = "Play something")
    public void bach(@Option(shortName = 'o') String outputDevice, @Option(shortName = 't') int tempo) throws IOException {
        MidiPortsManager m = new MidiPortsManager();
        m.collectHardwareDevices();
        m.listPorts();
        try (var out = m.openOutput(outputDevice)) {
            sequencer.playResource(out, "midi/bach_prelude_c_major_846.mid", tempo);
        }
    }

    @Command(name = "play1", description = "Play something")
    public void play1(@Option(shortName = 'o') String outputDevice, @Option(shortName = 'c') String clockDevice, @Option(shortName = 't') int tempo) throws IOException {
        MidiPortsManager m = new MidiPortsManager();
        m.collectHardwareDevices();
        m.listPorts();
        try (var clock = m.openOutput(clockDevice)) {
            try (var out = m.openOutput(outputDevice)) {
                sequencer.playSequence(MidiClockType.SEQ, clock, out, tempo);
            }
        }
    }

    @Command(name = "play2", description = "Play something")
    public void play2(@Option(shortName = 'o') String outputDevice, @Option(shortName = 'c') String clockDevice, @Option(shortName = 't') int tempo) throws IOException {
        MidiPortsManager m = new MidiPortsManager();
        m.collectHardwareDevices();
        m.listPorts();
        try (var clock = m.openOutput(clockDevice)) {
            try (var out = m.openOutput(outputDevice)) {
                sequencer.playSequence(MidiClockType.TMR, clock, out, tempo);
            }
        }
    }
}
