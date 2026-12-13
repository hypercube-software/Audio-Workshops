package com.hypercube.workshop.audioworkshop.synth.sine;

import com.hypercube.workshop.audioworkshop.api.device.AudioDeviceManager;
import com.hypercube.workshop.audioworkshop.api.errors.AudioError;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.shell.core.command.annotation.Command;
import org.springframework.shell.core.command.annotation.Option;
import org.springframework.stereotype.Component;

import java.io.File;

@Slf4j
@Component
@AllArgsConstructor
public class AudioSineCLI {
    private final AudioSine audioSine;

    @Command(name = "file", description = "Play a file")
    public void file(@Option(shortName = 'o') String outputDevice, @Option(shortName = 'f') File file, @Option(shortName = 'l') int loops) {
        AudioDeviceManager m = new AudioDeviceManager();
        m.collectDevices();
        m.getOutput(outputDevice)
                .ifPresentOrElse(d -> audioSine.playFile(d, file, loops), () -> log.error("Device not found:" + outputDevice));
    }

    @Command(name = "sine", description = "Play a sine in a precalculated samples")
    public void sine(@Option(shortName = 'o') String outputDevice) {
        AudioDeviceManager m = new AudioDeviceManager();
        m.collectDevices();
        var out = m.getOutput(outputDevice)
                .orElseThrow(() -> new AudioError("Device not found:" + outputDevice));
        out.logFormats();
        audioSine.playSine(out);
    }

    @Command(name = "vco", description = "Play a sine  in real time")
    public void vco(@Option(shortName = 'o') String outputDevice) {
        AudioDeviceManager m = new AudioDeviceManager();
        m.collectDevices();
        m.getOutput(outputDevice)
                .ifPresentOrElse(audioSine::vco, () -> log.error("Device not found:" + outputDevice));
    }

    @Command(name = "gen", description = "Generate a signal in a file")
    public void gen(@Option(shortName = 'n') int midiNote, @Option(shortName = 'f') File file) {
        audioSine.generateFile(midiNote, file);
    }
}
