package com.hypercube.workshop.midiworkshop.clock;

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
public class MidiClockCLI {
    private final MidiClockExample clock;


    @Command(name = "clock", description = "Send a MIDI Clock at a given tempo")
    public void clock(@Option(shortName = 'o') String outputDevice, @Option(shortName = 'c') MidiClockType clockType, @Option(shortName = 't') int tempo) throws IOException {
        MidiPortsManager m = new MidiPortsManager();
        m.collectHardwareDevices();
        try (var out = m.openOutput(outputDevice)) {
            clock.startClock(clockType, out, tempo);
        }
    }
}
