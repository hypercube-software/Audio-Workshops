package com.hypercube.workshop.midiworkshop.monitor;

import com.hypercube.workshop.midiworkshop.api.MidiPortsManager;
import com.hypercube.workshop.midiworkshop.api.ports.local.in.MidiInPort;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.shell.core.command.annotation.Command;
import org.springframework.shell.core.command.annotation.Option;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.List;

@Component
@Slf4j
@AllArgsConstructor
public class MidiMonitorCLI {
    private final MidiMonitor midiMonitor;

    @Command(name = "monitor", description = "Monitor MIDI input")
    public void monitor(@Option(shortName = 'i', defaultValue = "") String inputDevice) throws IOException {
        MidiPortsManager m = new MidiPortsManager();
        m.collectHardwareDevices();
        if (!inputDevice.isEmpty()) {
            try (var in = m.openInput(inputDevice)) {
                midiMonitor.monitor(in);
            }
        } else {
            try (var in = m.openInputs(m.getInputs())) {
                midiMonitor.monitor(in);
            }
        }

    }

    @Command(name = "filter", description = "Read MIDI input and send to another MIDI output")
    public void filter(@Option(shortName = 'i', defaultValue = "") String inputDevice, @Option(shortName = 'o') String outputDevice) throws IOException {
        MidiPortsManager m = new MidiPortsManager();
        m.collectHardwareDevices();
        if (!inputDevice.isEmpty()) {
            try (var in = m.openInput(inputDevice)) {
                try (var out = m.openOutput(outputDevice)) {
                    midiMonitor.filter(in, out);
                }
            }
        } else {
            // Beware of infinite loop backs ! we retire the outputDevice from the list of inputDevices
            List<MidiInPort> inputDevices = m.getInputs()
                    .stream()
                    .filter(d -> !d.getName()
                            .equals(outputDevice))
                    .toList();
            try (var in = m.openInputs(inputDevices)) {
                try (var out = m.openOutput(outputDevice)) {
                    midiMonitor.filter(in, out);
                }
            }
        }
    }

    @Command(name = "list", description = "List MIDI devices")
    public void list() {
        MidiPortsManager m = new MidiPortsManager();
        m.collectHardwareDevices();
        m.getInputs()
                .forEach(d -> log.info("INPUT  Device '{}'", d.getName()));
        m.getOutputs()
                .forEach(d -> log.info("OUTPUT Device '{}'", d.getName()));
    }

}
