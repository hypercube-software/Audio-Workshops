package com.hypercube.workshop.audioworkshop.synth;

import com.hypercube.workshop.audioworkshop.api.device.AudioDeviceManager;
import com.hypercube.workshop.midiworkshop.api.MidiPortsManager;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.shell.core.command.annotation.Command;
import org.springframework.shell.core.command.annotation.Option;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Slf4j
@Component
@AllArgsConstructor
public class AudioSynthCLI {
    private final AudioSynth audioSynth;

    @Command(name = "synth", description = "Play a sine  in real time")
    public void synth(@Option(shortName = 'i') String inputDevice, @Option(shortName = 'o') String outputDevice) throws IOException {
        var audioMgr = new AudioDeviceManager();
        audioMgr.collectDevices();

        MidiPortsManager m = new MidiPortsManager();
        m.collectHardwareDevices();
        try (var in = m.openInput(inputDevice)) {
            audioMgr.getOutput(outputDevice)
                    .ifPresentOrElse(audio -> audioSynth.synth(in, audio),
                            () -> log.error("Audio Device not found:" + outputDevice));
        }
    }

    @Command(name = "list", description = "List Audio devices")
    public void list() {
        AudioDeviceManager m = new AudioDeviceManager();
        m.collectDevices();
        m.getInputs()
                .forEach(d -> log.info(String.format("AUDIO INPUT  Device \"%s\"", d.getName())));
        m.getOutputs()
                .forEach(d -> log.info(String.format("AUDIO OUTPUT Device \"%s\"", d.getName())));

        MidiPortsManager midi = new MidiPortsManager();
        midi.collectHardwareDevices();
        midi.getInputs()
                .forEach(d -> log.info(String.format("MIDI INPUT  Device \"%s\"", d.getName())));
        midi.getOutputs()
                .forEach(d -> log.info(String.format("MIDI OUTPUT Device \"%s\"", d.getName())));
    }
}
