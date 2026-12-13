package com.hypercube.workshop.audioworkshop.record;

import com.hypercube.workshop.audioworkshop.api.device.AudioDeviceManager;
import com.hypercube.workshop.audioworkshop.api.errors.AudioError;
import com.hypercube.workshop.audioworkshop.api.format.PCMBufferFormat;
import com.hypercube.workshop.audioworkshop.api.pcm.BitDepth;
import com.hypercube.workshop.audioworkshop.api.pcm.PCMEncoding;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.shell.core.command.annotation.Command;
import org.springframework.shell.core.command.annotation.Option;
import org.springframework.stereotype.Component;

import java.io.File;
import java.io.IOException;
import java.nio.ByteOrder;
import java.util.concurrent.TimeUnit;

@Slf4j
@Component
@AllArgsConstructor
public class RecordCLI {
    public static final int BUFFER_DURATION_MS = 250;

    @Command(name = "record-wav", description = "Record audio input")
    public void recordWAV(@Option(shortName = 'i') String inputDevice, @Option(shortName = 'f') File wavFile) {
        AudioDeviceManager m = new AudioDeviceManager();
        m.collectDevices();
        m.getInputs()
                .forEach(d -> d.logFormats());
        PCMBufferFormat format = new PCMBufferFormat(BUFFER_DURATION_MS, 44100, BitDepth.BIT_DEPTH_16, 2, PCMEncoding.SIGNED, ByteOrder.LITTLE_ENDIAN);
        var in = m.getInput(inputDevice)
                .orElseThrow(() -> new AudioError("Device not found:" + inputDevice));
        log.info("Record 4 seconds of audio into {}", wavFile);
        SimpleRecorder simpleRecorder = new SimpleRecorder();
        simpleRecorder.recordWAV(in, format, wavFile);
    }

    @Command(name = "listen", description = "Record audio input and monitor at the same time")
    public void listen(@Option(shortName = 'i') String inputDevice, @Option(shortName = 'o') String outputDevice, @Option(shortName = 'f') File wavFile) {
        AudioDeviceManager m = new AudioDeviceManager();
        m.collectDevices();
        m.getInputs()
                .forEach(d -> d.logFormats());
        m.getOutputs()
                .forEach(d -> log.info("OUTPUT: " + d.getName()));
        PCMBufferFormat format = new PCMBufferFormat(BUFFER_DURATION_MS, 44100, BitDepth.BIT_DEPTH_16, 2, PCMEncoding.SIGNED, ByteOrder.LITTLE_ENDIAN);
        var in = m.getInput(inputDevice)
                .orElseThrow(() -> new AudioError("Device not found:" + inputDevice));
        var out = m.getOutput(outputDevice)
                .orElseThrow(() -> new AudioError("Device not found:" + outputDevice));
        int durationInSec = 10;
        log.info("Record {} seconds of audio into {}", durationInSec, wavFile);
        try (MonitorRecorder monitorRecorder = new MonitorRecorder(wavFile, format, durationInSec, TimeUnit.SECONDS)) {
            monitorRecorder.recordWithMonitoring(in, out, format);
        } catch (IOException e) {
            throw new AudioError(e);
        }
    }
}
