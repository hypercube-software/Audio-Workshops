package com.hypercube.workshop.synthripper.config;

import tools.jackson.databind.MapperFeature;
import tools.jackson.core.JacksonException;
import tools.jackson.dataformat.yaml.YAMLMapper;
import com.hypercube.workshop.midiworkshop.api.config.ConfigHelper;
import com.hypercube.workshop.midiworkshop.api.sysex.library.MidiDeviceLibrary;
import com.hypercube.workshop.synthripper.SynthRipperApplication;
import com.hypercube.workshop.synthripper.model.SynthRipperError;
import com.hypercube.workshop.synthripper.model.config.SynthRipperConfiguration;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.io.File;

@Service
@RequiredArgsConstructor
public class ConfigFactory {
    private final MidiDeviceLibrary midiDeviceLibrary;

    public SynthRipperConfiguration loadConfig(File configFile) {
        try {
            midiDeviceLibrary.load(ConfigHelper.getApplicationFolder(SynthRipperApplication.class));

            var mapper = YAMLMapper.builder()
                    .disable(MapperFeature.DETECT_PARAMETER_NAMES)
                    .build();

            SynthRipperConfiguration conf = mapper.readValue(configFile, SynthRipperConfiguration.class);
            conf.setConfigFile(configFile);
            conf.setMidiDeviceLibrary(midiDeviceLibrary);
            return conf;
        } catch (JacksonException e) {
            throw new SynthRipperError(e);
        }
    }
}
