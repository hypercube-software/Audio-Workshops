package com.hypercube.workshop.synthripper;

import com.hypercube.workshop.audioworkshop.api.device.AudioDeviceManager;
import com.hypercube.workshop.midiworkshop.api.MidiPortsManager;
import com.hypercube.workshop.midiworkshop.api.errors.MidiError;
import com.hypercube.workshop.synthripper.config.ConfigFactory;
import com.hypercube.workshop.synthripper.model.SynthRipperError;
import com.hypercube.workshop.synthripper.model.config.SynthRipperConfiguration;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.shell.core.command.annotation.Command;
import org.springframework.shell.core.command.annotation.Option;
import org.springframework.stereotype.Component;

import java.io.File;
import java.io.IOException;

@Slf4j
@Component
@RequiredArgsConstructor
public class SynthRipperCLI {

    public static final String DEVICE_NOT_FOUND = "Device not found:";
    private final SynthRipper synthRipper;
    private final ConfigFactory configFactory;
    private SynthRipperConfiguration config;

    @Command(name = "info", description = "Get device infos")
    public void info(@Option(shortName = 'v', defaultValue = "false") boolean verbose) {
        log.info("Available devices:");
        MidiPortsManager midiPortsManager = new MidiPortsManager();
        midiPortsManager.collectHardwareDevices();
        midiPortsManager.getOutputs()
                .forEach(d -> log.info("MIDI OUT : " + d.getName()));

        AudioDeviceManager audioDeviceManager = new AudioDeviceManager();
        audioDeviceManager.collectDevices();
        audioDeviceManager.getInputs()
                .forEach(d -> {
                    if (verbose) {
                        d.logFormats();
                    } else {
                        log.info("AUDIO IN : " + d.getName());
                    }
                });
        audioDeviceManager.getOutputs()
                .forEach(d -> {
                    if (verbose) {
                        d.logFormats();
                    } else {
                        log.info("AUDIO OUT: " + d.getName());
                    }
                });
    }

    @Command(name = "rip", description = "Record audio input")
    public void rip(@Option(shortName = 'c') String configFile) {
        config = configFactory.loadConfig(new File(configFile));
        config.getSelectedPresets();
        MidiPortsManager midiPortsManager = new MidiPortsManager();
        midiPortsManager.collectHardwareDevices();

        AudioDeviceManager audioDeviceManager = new AudioDeviceManager();
        audioDeviceManager.collectDevices();

        var audioInputDevice = audioDeviceManager.getInput(config.getPorts()
                        .getInputAudioDevice())
                .orElseThrow(() -> new SynthRipperError(DEVICE_NOT_FOUND + config.getPorts()
                        .getInputAudioDevice()));
        var audioOutputDevice = audioDeviceManager.getOutput(config.getPorts()
                        .getOutputAudioDevice())
                .orElseThrow(() -> new SynthRipperError(DEVICE_NOT_FOUND + config.getPorts()
                        .getOutputAudioDevice()));
        var outputMidiDevice = config.getDevice().getOutputMidiDevice();
        if (outputMidiDevice == null) {
            throw new MidiError("No output MIDI device configured for device: " + config.getDevice().getDeviceName());
        }
        var midiOutPort = midiPortsManager.getOutput(outputMidiDevice)
                .orElseThrow(() -> new MidiError(DEVICE_NOT_FOUND + outputMidiDevice));
        try {
            synthRipper.init(config);
            synthRipper.recordSynth(audioInputDevice, audioOutputDevice, midiOutPort);
        } catch (IOException e) {
            midiOutPort.sendAllOff();
            throw new SynthRipperError(e);
        }

    }
}
