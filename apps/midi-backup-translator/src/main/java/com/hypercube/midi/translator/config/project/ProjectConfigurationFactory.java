package com.hypercube.midi.translator.config.project;

import tools.jackson.databind.MapperFeature;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.module.SimpleModule;
import tools.jackson.dataformat.yaml.YAMLMapper;
import com.hypercube.midi.translator.MidiBackupTranslator;
import com.hypercube.midi.translator.config.project.translation.MidiTranslation;
import com.hypercube.midi.translator.config.yaml.MidiTranslationDeserializer;
import com.hypercube.midi.translator.error.ConfigError;
import com.hypercube.workshop.midiworkshop.api.config.ConfigHelper;
import com.hypercube.workshop.midiworkshop.api.sysex.library.MidiDeviceLibrary;
import com.hypercube.workshop.midiworkshop.api.sysex.library.MidiRequestSequence;
import com.hypercube.workshop.midiworkshop.api.sysex.library.device.MidiDeviceDefinition;
import com.hypercube.workshop.midiworkshop.api.sysex.library.io.MidiDeviceRequester;
import com.hypercube.workshop.midiworkshop.api.sysex.macro.CommandCall;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.File;
import java.util.List;
import java.util.Optional;

@Component
@RequiredArgsConstructor
@Slf4j
public class ProjectConfigurationFactory {
    private final MidiDeviceLibrary midiDeviceLibrary;
    private final MidiDeviceRequester midiDeviceRequester;

    @Value("${mbt-config:./config.yml}")
    private File configFile;

    public void forge() {

    }

    public ProjectConfiguration loadConfig() {
        loadLibary();
        if (configFile.exists()) {
            log.info("Loading project configuration from  %s...".formatted(configFile.getAbsolutePath()));
            SimpleModule module = new SimpleModule();
            module.addDeserializer(MidiTranslation.class, new MidiTranslationDeserializer(midiDeviceLibrary, midiDeviceRequester, configFile));
            var mapper = YAMLMapper.builder()
                    .addModule(module)
                    .disable(MapperFeature.DETECT_PARAMETER_NAMES)
                    .build();
            try {
                ProjectConfiguration config = mapper.readValue(configFile, ProjectConfiguration.class);
                config.getDevices()
                        .forEach(projectDevice -> {
                            setDefaultDeviceSettings(projectDevice);
                            projectDevice.setDumpRequestTemplates(
                                    forgeMidiRequestSequences(projectDevice));
                        });
                config.getTranslations()
                        .forEach(t -> config.getTranslationsMap()
                                .put(t.getCc(), t));
                return config;
            } catch (JacksonException e) {
                throw new ConfigError(e);
            }
        } else {
            log.warn("The project config does not exists: " + configFile.getAbsolutePath());
            return new ProjectConfiguration();
        }
    }

    /**
     * Convert a macro definition to a {@link MidiRequestSequence}
     * <p>This method is public because we use it if a macro is passed from command line</p>
     *
     * @param device               The device that should receive this midi request
     * @param rawRequestDefinition Definition of the macro
     * @return The {@link MidiRequestSequence}
     */
    public MidiRequestSequence forgeMidiRequestSequence(ProjectDevice device, String rawRequestDefinition) {
        var deviceDefinition = midiDeviceLibrary.getDevice(device.getName())
                .orElseThrow();
        return CommandCall.parse(deviceDefinition, rawRequestDefinition)
                .stream()
                .map(commandCall -> midiDeviceRequester.forgeMidiRequestSequence(deviceDefinition, commandCall))
                .findFirst()
                .orElseThrow();

    }

    public Optional<MidiDeviceDefinition> getLibraryDeviceFromMidiPort(String midiPort) {
        loadLibary();
        return midiDeviceLibrary.getDeviceFromMidiPort(midiPort);
    }

    public Optional<ProjectDevice> getDefaultProjectDevice(String deviceName) {
        loadLibary();
        return midiDeviceLibrary.getDevice(deviceName)
                .map(this::forgeDefaultProjectDevice);
    }

    private void loadLibary() {
        if (!midiDeviceLibrary.isLoaded()) {
            midiDeviceLibrary.load(ConfigHelper.getApplicationFolder(MidiBackupTranslator.class));
        }
    }

    /**
     * If the device is defined in the library and some values are not already set, try to fill the gap with what we have
     *
     * @param device
     */
    private void setDefaultDeviceSettings(ProjectDevice device) {
        midiDeviceLibrary.getDevice(device.getName())
                .ifPresent(def -> {
                    if (device.getInactivityTimeoutMs() == null) {
                        device.setInactivityTimeoutMs(def.getInactivityTimeoutMs());
                    }
                    if (device.getSysExPauseMs() == null) {
                        device.setSysExPauseMs(def.getSysExPauseMs());
                    }
                    if (device.getOutputBandWidth() == null) {
                        device.setOutputBandWidth(def.getOutputBandWidth());
                    }
                    if (device.getInputMidiDevice() == null) {
                        device.setInputMidiDevice(def.getInputMidiDevice());
                    }
                    if (device.getOutputMidiDevice() == null) {
                        device.setOutputMidiDevice(def.getOutputMidiDevice());
                    }
                });
    }

    /**
     * Take all macro definition of a {@link ProjectDevice} and forge a list of MidiRequestSequence to execute them
     *
     * @param device A device declared in the configuration of a project
     * @return List of {@link MidiRequestSequence} to execute
     */
    private List<MidiRequestSequence> forgeMidiRequestSequences(ProjectDevice device) {
        return device.getDumpRequests()
                .stream()
                .map(rawRequestDefinition -> forgeMidiRequestSequence(device, rawRequestDefinition)
                )
                .toList();
    }

    private ProjectDevice forgeDefaultProjectDevice(MidiDeviceDefinition midiDeviceDefinition) {
        ProjectDevice pd = new ProjectDevice();
        pd.setName(midiDeviceDefinition.getDeviceName());
        pd.setOutputBandWidth(midiDeviceDefinition.getOutputBandWidth());
        pd.setInputMidiDevice(midiDeviceDefinition.getInputMidiDevice());
        pd.setOutputMidiDevice(midiDeviceDefinition.getOutputMidiDevice());
        pd.setSysExPauseMs(midiDeviceDefinition.getSysExPauseMs());
        pd.setInactivityTimeoutMs(midiDeviceDefinition.getInactivityTimeoutMs());
        return pd;
    }
}
