package com.hypercube.mpm.config;

import com.hypercube.workshop.midiworkshop.api.errors.MidiConfigError;
import com.hypercube.workshop.midiworkshop.api.sysex.library.MidiDeviceLibrary;
import lombok.experimental.UtilityClass;
import lombok.extern.slf4j.Slf4j;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * Resolve every folder MPM reads from or writes to.
 *
 * <p>The application can run in three contexts:</p>
 * <ul>
 *     <li><b>IDE</b>: the folders are the ones of the module, exactly as before. The device library is
 *     the one pointed by {@code MDL_FOLDER}, or {@code <module>/devices-library} when it is not set.</li>
 *     <li><b>Installed application</b>: the launcher sets {@code -Dmpm-packaged=true} and the folders
 *     live in the per-user data folder, which is always writable. The program folder stays read-only.</li>
 *     <li><b>Portable archive</b> (JAR unzipped anywhere): no system property, so the folders stay next
 *     to the JAR, like the IDE case.</li>
 * </ul>
 *
 * <p>The path resolution itself lives in {@link MpmDataFolder}, which deliberately has no logger.
 * The device library is resolved, in that order, from the environment variable
 * {@link MidiDeviceLibrary#ENV_MDL_FOLDER} ({@code MDL_FOLDER}), then from
 * {@code <data folder>/devices-library}. When the library does not exist yet and the JAR is shipped
 * with a seed library, {@link #ensureDeviceLibrary()} copies the missing files. Existing files are
 * never overridden, so the patches, the banks and the {@code -user.yml} files of the end user survive
 * an application upgrade.</p>
 */
@Slf4j
@UtilityClass
public class MpmFolders {
    /**
     * Overrides the data folder, for a shared or a test installation.
     */
    public static final String PROPERTY_DATA_FOLDER = MpmDataFolder.PROPERTY_DATA_FOLDER;
    public static final String ENV_DATA_FOLDER = MpmDataFolder.ENV_DATA_FOLDER;
    /**
     * Set by the installers of the application. It switches the data folder to the per-user folder of the OS.
     */
    public static final String PROPERTY_PACKAGED = MpmDataFolder.PROPERTY_PACKAGED;
    public static final String DEVICES_LIBRARY_FOLDER = MpmDataFolder.DEVICES_LIBRARY_FOLDER;
    public static final String LOGS_FOLDER = MpmDataFolder.LOGS_FOLDER;
    public static final String NETWORKING_FOLDER = MpmDataFolder.NETWORKING_FOLDER;
    public static final String FAVORITES_FILE = MpmDataFolder.FAVORITES_FILE;
    public static final String CONFIG_FILE = MpmDataFolder.CONFIG_FILE;
    public static final String REMOTE_ACCESS_FILE = MpmDataFolder.REMOTE_ACCESS_FILE;
    public static final String SONOBUS_SERVER_SETUP_FILE = MpmDataFolder.SONOBUS_SERVER_SETUP_FILE;
    public static final String SONOBUS_CLIENT_SETUP_FILE = MpmDataFolder.SONOBUS_CLIENT_SETUP_FILE;
    public static final String SONOBUS_USER_SETTINGS_BACKUP_FILE = MpmDataFolder.SONOBUS_USER_SETTINGS_BACKUP_FILE;
    public static final String SONOBUS_SERVER_LOG_FILE = MpmDataFolder.SONOBUS_SERVER_LOG_FILE;
    public static final String SONOBUS_CLIENT_LOG_FILE = MpmDataFolder.SONOBUS_CLIENT_LOG_FILE;
    public static final String LOG_FILE = MpmDataFolder.LOG_FILE;
    public static final String APPLICATION_FOLDER_NAME = MpmDataFolder.APPLICATION_FOLDER_NAME;
    /**
     * Files owned by the end user: they are never copied from the seed library.
     */
    private static final List<String> USER_FILE_SUFFIXES = List.of("-user.yml", "-user.yaml", ".syx");

    /**
     * @return the folder holding the user settings: favorites, project configuration and logs
     */
    public File getDataFolder() {
        return MpmDataFolder.getDataFolder();
    }

    public File getLogsFolder() {
        return MpmDataFolder.getLogsFolder();
    }

    public File getNetworkingFolder() {
        return MpmDataFolder.getNetworkingFolder();
    }

    public File getFavoritesFile() {
        return MpmDataFolder.getFavoritesFile();
    }

    public File getConfigFile() {
        return MpmDataFolder.getConfigFile();
    }

    public File getRemoteAccessFile() {
        return MpmDataFolder.getRemoteAccessFile();
    }

    public File getSonoBusServerSetupFile() {
        return MpmDataFolder.getSonoBusServerSetupFile();
    }

    public File getSonoBusClientSetupFile() {
        return MpmDataFolder.getSonoBusClientSetupFile();
    }

    public File getSonoBusUserSettingsBackupFile() {
        return MpmDataFolder.getSonoBusUserSettingsBackupFile();
    }

    public File getSonoBusServerLogFile() {
        return MpmDataFolder.getSonoBusServerLogFile();
    }

    public File getSonoBusClientLogFile() {
        return MpmDataFolder.getSonoBusClientLogFile();
    }

    public File getLogFile() {
        return MpmDataFolder.getLogFile();
    }

    /**
     * @return the folder containing the MIDI device definitions, the custom banks and their patches
     */
    public File getDeviceLibraryFolder() {
        return MpmDataFolder.getDeviceLibraryFolder();
    }

    /**
     * @return the folder of the sources: the module folder in the IDE, the folder of the JAR otherwise
     */
    public File getApplicationFolder() {
        return MpmDataFolder.getApplicationFolder();
    }

    /**
     * @return the folder holding the running classes or JAR, so the seed library shipped next to them
     */
    public File getCodeSourceFolder() {
        return MpmDataFolder.getCodeSourceFolder();
    }

    /**
     * @return the user data folder of the operating system, without the {@code MPM_DATA_FOLDER} override
     */
    public File getPlatformDataFolder() {
        return MpmDataFolder.getPlatformDataFolder();
    }

    /**
     * Copy the device library shipped with the application into the data folder.
     * <p>Only the missing files are copied: the patches, the banks and the {@code -user.yml} files of the
     * end user are preserved, and a new device shipped by an upgrade appears without a reinstall.</p>
     */
    public void ensureDeviceLibrary() {
        File library = getDeviceLibraryFolder();
        Optional<File> seed = getSeedDeviceLibraryFolder();
        if (seed.isEmpty()) {
            log.debug("No seed device library found, the device library is expected in {}", library.getAbsolutePath());
            return;
        }
        File seedFolder = seed.get();
        if (seedFolder.equals(library)) {
            // Portable archive: the library shipped with the application is the library of the user
            return;
        }
        try {
            int copiedFiles = copyMissingFiles(seedFolder, library);
            if (copiedFiles > 0) {
                log.info("Device library initialized in {} ({} files copied from {})", library.getAbsolutePath(), copiedFiles, seedFolder.getAbsolutePath());
            }
        } catch (MidiConfigError e) {
            // A read-only data folder must not hide the real error: the library load reports it
            log.error("Unable to initialize the device library in {}", library.getAbsolutePath(), e);
        }
    }

    /**
     * The seed library is the {@code devices-library} folder shipped next to the classes or the JAR.
     */
    private Optional<File> getSeedDeviceLibraryFolder() {
        List<File> candidates = new ArrayList<>();
        candidates.add(getCodeSourceFolder());
        try {
            candidates.add(getApplicationFolder());
        } catch (RuntimeException e) {
            // The code source is enough to find the seed library, the application folder is only a fallback
            log.debug("Unable to resolve the application folder", e);
        }
        return candidates.stream()
                .map(folder -> new File(folder, DEVICES_LIBRARY_FOLDER))
                .filter(File::isDirectory)
                .findFirst();
    }

    private boolean isUserFile(Path path) {
        String filename = path.getFileName()
                .toString();
        return USER_FILE_SUFFIXES.stream()
                .anyMatch(filename::endsWith);
    }

    private int copyMissingFiles(File source, File target) {
        return copyMissingFiles(source.toPath(), target.toPath());
    }

    /**
     * Copy the regular files of {@code source} missing from {@code target}, ignoring the files owned by the
     * end user. Package private so the copy rule is checked by the tests.
     *
     * @return the number of copied files
     */
    int copyMissingFiles(Path sourcePath, Path targetPath) {
        try (Stream<Path> files = Files.walk(sourcePath)) {
            List<Path> filesToCopy = files.filter(Files::isRegularFile)
                    .filter(path -> !isUserFile(path))
                    .filter(path -> !Files.exists(targetPath.resolve(sourcePath.relativize(path))))
                    .toList();
            for (Path file : filesToCopy) {
                Path destination = targetPath.resolve(sourcePath.relativize(file));
                Files.createDirectories(destination.getParent());
                Files.copy(file, destination);
            }
            return filesToCopy.size();
        } catch (IOException e) {
            throw new MidiConfigError("Unable to initialize the device library in " + targetPath.toAbsolutePath(), e);
        }
    }
}
