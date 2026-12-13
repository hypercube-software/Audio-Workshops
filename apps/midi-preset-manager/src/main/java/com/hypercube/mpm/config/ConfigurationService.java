package com.hypercube.mpm.config;

import tools.jackson.databind.MapperFeature;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.SerializationFeature;
import tools.jackson.databind.module.SimpleModule;
import tools.jackson.dataformat.yaml.YAMLMapper;
import com.hypercube.mpm.model.Patch;
import com.hypercube.mpm.javafx.bootstrap.StartupLog;
import com.hypercube.util.javafx.yaml.ObservableSerializer;
import com.hypercube.workshop.midiworkshop.api.MidiPortsManager;
import com.hypercube.workshop.midiworkshop.api.sysex.library.MidiDeviceLibrary;
import jakarta.annotation.PostConstruct;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;

@Service
@RequiredArgsConstructor
@Slf4j
public class ConfigurationService {
    private final MidiDeviceLibrary midiDeviceLibrary;
    private final MidiPortsManager midiPortsManager;
    /**
     * Project file given on the command line. When it is empty, the project is stored in the MPM data folder.
     */
    @Value("${mpm-config:}")
    private String configFileParameter;
    @Setter
    @Getter
    private File configFile;
    private Favorites favorites;

    private ProjectConfiguration projectConfiguration;

    @PostConstruct
    void initFolders() {
        configFile = configFileParameter == null || configFileParameter.isBlank()
                ? MpmFolders.getConfigFile()
                : new File(configFileParameter);
        log.info("MPM data folder: {}", MpmFolders.getDataFolder()
                .getAbsolutePath());
        log.info("MPM device library: {}", MpmFolders.getDeviceLibraryFolder()
                .getAbsolutePath());
    }

    public ProjectConfiguration getProjectConfiguration() {
        if (projectConfiguration == null) {
            loadConfig();
        }
        return projectConfiguration;
    }

    public void loadConfig() {
        midiPortsManager.collectHardwareDevices();
        StartupLog.mark("MIDI ports enumerated");
        loadMidiDeviceLibrary();
        StartupLog.mark("device library loaded");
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
            StartupLog.mark("project configuration loaded");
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
        MpmFolders.ensureDeviceLibrary();
        midiDeviceLibrary.loadLibrary(MpmFolders.getDeviceLibraryFolder());
        midiDeviceLibrary.getDevices()
                .values()
                .forEach(midiDeviceLibrary::collectCustomBanksAndPatches);
    }

    private void initEmptyConfig() throws IOException {
        File folder = configFile.getParentFile();
        if (folder != null) {
            Files.createDirectories(folder.toPath());
        }
        projectConfiguration = new ProjectConfiguration();
        saveConfig();
    }

    private void saveFavoritePatches(Favorites favorites) {
        File file = MpmFolders.getFavoritesFile();
        File folder = file.getParentFile();
        if (folder != null) {
            try {
                Files.createDirectories(folder.toPath());
            } catch (IOException e) {
                throw new ConfigError(e);
            }
        }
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

    private Favorites loadFavoritePatches() {
        File file = MpmFolders.getFavoritesFile();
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
