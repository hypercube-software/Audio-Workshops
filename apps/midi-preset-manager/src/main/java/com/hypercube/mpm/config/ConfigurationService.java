package com.hypercube.mpm.config;

import tools.jackson.databind.MapperFeature;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.SerializationFeature;
import tools.jackson.databind.module.SimpleModule;
import tools.jackson.dataformat.yaml.YAMLMapper;
import com.hypercube.mpm.MidiPresetManagerApplication;
import com.hypercube.mpm.model.Patch;
import com.hypercube.util.javafx.yaml.ObservableSerializer;
import com.hypercube.workshop.midiworkshop.api.MidiPortsManager;
import com.hypercube.workshop.midiworkshop.api.config.ConfigHelper;
import com.hypercube.workshop.midiworkshop.api.sysex.library.MidiDeviceLibrary;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.File;
import java.io.IOException;

@Service
@RequiredArgsConstructor
@Slf4j
public class ConfigurationService {
    private final MidiDeviceLibrary midiDeviceLibrary;
    private final MidiPortsManager midiPortsManager;
    @Value("${mpm-config:./mpm-config.yml}")
    @Setter
    @Getter
    private File configFile;
    private Favorites favorites;

    private ProjectConfiguration projectConfiguration;

    public ProjectConfiguration getProjectConfiguration() {
        if (projectConfiguration == null) {
            loadConfig();
        }
        return projectConfiguration;
    }

    public void loadConfig() {
        midiPortsManager.collectHardwareDevices();
        loadMidiDeviceLibrary();
        favorites = loadFavoritePatches();
        try {
            if (!configFile.exists() || configFile.length() == 0) {
                initEmptyConfig();
            }
            log.info("Loading project configuration from  {}...", configFile.getAbsolutePath());
            var mapper = YAMLMapper.builder()
                    .disable(MapperFeature.DETECT_PARAMETER_NAMES)
                    .build();
            ProjectConfiguration config = mapper.readValue(configFile, ProjectConfiguration.class);
            config.setMidiDeviceLibrary(midiDeviceLibrary);
            config.setMidiPortsManager(midiPortsManager);
            projectConfiguration = config;
        } catch (IOException e) {
            throw new ConfigError(e);
        }
    }

    public void saveConfig() {
        SimpleModule observableModule = new SimpleModule("observableModule");
        observableModule.setSerializerModifier(new ObservableSerializer());
        var mapper = YAMLMapper.builder()
                .enable(SerializationFeature.ORDER_MAP_ENTRIES_BY_KEYS)
                .addModule(observableModule)
                .disable(MapperFeature.DETECT_PARAMETER_NAMES)
                .build();
        try {
            mapper.writeValue(configFile, projectConfiguration);
        } catch (JacksonException e) {
            throw new ConfigError(e);
        }
    }

    public void updateFavorites(Patch patch) {
        favorites.updateFavorites(patch);
        saveFavoritePatches(favorites);
    }

    public Patch getScoredPatchFromFavorite(Patch patch) {
        int idx = favorites.getFavorites()
                .indexOf(patch);
        if (idx != -1) {
            patch.setScore(favorites.getFavorites()
                    .get(idx)
                    .getScore());
        }
        return patch;
    }

    public void forceLoadMidiDeviceLibrary() {
        midiDeviceLibrary.load(ConfigHelper.getApplicationFolder(MidiPresetManagerApplication.class));
        midiDeviceLibrary.getDevices()
                .values()
                .forEach(midiDeviceLibrary::collectCustomBanksAndPatches);
    }

    private void initEmptyConfig() throws IOException {
        projectConfiguration = new ProjectConfiguration();
        saveConfig();
    }

    private void saveFavoritePatches(Favorites favorites) {
        File file = getFavoriteFile();
        SimpleModule observableModule = new SimpleModule("observableModule");
        observableModule.setSerializerModifier(new ObservableSerializer());
        var mapper = YAMLMapper.builder()
                .addModule(observableModule)
                .disable(MapperFeature.DETECT_PARAMETER_NAMES)
                .build();
        try {
            mapper.writeValue(file, favorites);
        } catch (JacksonException e) {
            throw new ConfigError(e);
        }
    }

    private File getFavoriteFile() {
        return new File(ConfigHelper.getApplicationFolder(MidiPresetManagerApplication.class), "favorite-patches.yaml");
    }

    private Favorites loadFavoritePatches() {
        File file = getFavoriteFile();
        if (file.exists() && file.length() > 0) {
            var mapper = YAMLMapper.builder()
                    .disable(MapperFeature.DETECT_PARAMETER_NAMES)
                    .build();
            try {
                return mapper.readValue(file, Favorites.class);
            } catch (JacksonException e) {
                throw new ConfigError(e);
            }
        } else {
            return new Favorites();
        }
    }

    private void loadMidiDeviceLibrary() {
        if (!midiDeviceLibrary.isLoaded()) {
            forceLoadMidiDeviceLibrary();
        }
    }
}
