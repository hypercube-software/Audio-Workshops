package com.hypercube.mpm.config;

import com.hypercube.mpm.MidiPresetManagerApplication;
import com.hypercube.workshop.midiworkshop.api.config.ConfigHelper;
import com.hypercube.workshop.midiworkshop.api.errors.MidiConfigError;
import com.hypercube.workshop.midiworkshop.api.sysex.library.MidiDeviceLibrary;
import lombok.experimental.UtilityClass;

import java.io.File;
import java.util.Locale;
import java.util.Optional;

/**
 * Resolve the user data folder and its files without any logger.
 *
 * <p>This class must never use SLF4J. {@code MidiPresetManagerApplication.main} resolves the log
 * file through it before any logger exists, so {@code mpm.log.folder} is already set when Logback
 * reads {@code logback.xml}. Loading a class with a logger field at that point would initialize
 * Logback with the default folder and send the log somewhere else (a read-only application folder
 * on Windows, the current folder in the IDE).</p>
 *
 * <p>Resolution order for the data folder:</p>
 * <ol>
 *     <li>system property {@code mpm-data-folder}</li>
 *     <li>environment variable {@code MPM_DATA_FOLDER}</li>
 *     <li>per-user data folder when {@code -Dmpm-packaged=true}, the application folder otherwise</li>
 * </ol>
 */
@UtilityClass
public class MpmDataFolder {
    /**
     * Overrides the data folder, for a shared or a test installation.
     */
    public static final String PROPERTY_DATA_FOLDER = "mpm-data-folder";
    public static final String ENV_DATA_FOLDER = "MPM_DATA_FOLDER";
    /**
     * Set by the installers of the application. It switches the data folder to the per-user folder of the OS.
     */
    public static final String PROPERTY_PACKAGED = "mpm-packaged";
    public static final String DEVICES_LIBRARY_FOLDER = "devices-library";
    public static final String LOGS_FOLDER = "logs";
    public static final String NETWORKING_FOLDER = "networking";
    public static final String FAVORITES_FILE = "favorite-patches.yml";
    public static final String CONFIG_FILE = "mpm-config.mpm";
    public static final String REMOTE_ACCESS_FILE = "remote-access.yml";
    public static final String SONOBUS_SERVER_SETUP_FILE = "sonobus-mpm-server.sonobus";
    public static final String SONOBUS_CLIENT_SETUP_FILE = "sonobus-mpm-client.sonobus";
    public static final String SONOBUS_USER_SETTINGS_BACKUP_FILE = "sonobus-user-settings.backup";
    public static final String SONOBUS_SERVER_LOG_FILE = "sonobus-server.log";
    public static final String SONOBUS_CLIENT_LOG_FILE = "sonobus-client.log";
    public static final String LOG_FILE = "MidiPresetManager.log";
    public static final String APPLICATION_FOLDER_NAME = "MidiPresetManager";

    /**
     * @return the folder holding the user settings: favorites, project configuration and logs
     */
    public File getDataFolder() {
        return getExplicitDataFolder().orElseGet(() -> isPackaged() ? getPlatformDataFolder() : getCodeSourceFolder());
    }

    public File getLogsFolder() {
        return new File(getDataFolder(), LOGS_FOLDER);
    }

    public File getNetworkingFolder() {
        return new File(getDataFolder(), NETWORKING_FOLDER);
    }

    public File getFavoritesFile() {
        return new File(getDataFolder(), FAVORITES_FILE);
    }

    public File getConfigFile() {
        return new File(getDataFolder(), CONFIG_FILE);
    }

    public File getRemoteAccessFile() {
        return new File(getNetworkingFolder(), REMOTE_ACCESS_FILE);
    }

    public File getSonoBusServerSetupFile() {
        return new File(getNetworkingFolder(), SONOBUS_SERVER_SETUP_FILE);
    }

    public File getSonoBusClientSetupFile() {
        return new File(getNetworkingFolder(), SONOBUS_CLIENT_SETUP_FILE);
    }

    public File getSonoBusUserSettingsBackupFile() {
        return new File(getNetworkingFolder(), SONOBUS_USER_SETTINGS_BACKUP_FILE);
    }

    public File getSonoBusServerLogFile() {
        return new File(getLogsFolder(), SONOBUS_SERVER_LOG_FILE);
    }

    public File getSonoBusClientLogFile() {
        return new File(getLogsFolder(), SONOBUS_CLIENT_LOG_FILE);
    }

    public File getLogFile() {
        return new File(getLogsFolder(), LOG_FILE);
    }

    /**
     * @return the folder containing the MIDI device definitions, the custom banks and their patches
     */
    public File getDeviceLibraryFolder() {
        return getExplicitDeviceLibraryFolder().orElseGet(() -> new File(getDataFolder(), DEVICES_LIBRARY_FOLDER));
    }

    /**
     * @return the folder of the sources: the module folder in the IDE, the folder of the JAR otherwise
     */
    public File getApplicationFolder() {
        return ConfigHelper.getApplicationFolder(MidiPresetManagerApplication.class);
    }

    /**
     * @return the folder holding the running classes or JAR, so the seed library shipped next to them
     */
    public File getCodeSourceFolder() {
        return getClassPathFolder().orElseGet(() -> {
            try {
                return getApplicationFolder();
            } catch (RuntimeException e) {
                throw new MidiConfigError("Unable to locate the code source of MPM", e);
            }
        });
    }

    /**
     * @return the user data folder of the operating system, without the {@code MPM_DATA_FOLDER} override
     */
    public File getPlatformDataFolder() {
        String os = System.getProperty("os.name", "")
                .toLowerCase(Locale.ROOT);
        File home = new File(System.getProperty("user.home", "."));
        if (os.startsWith("windows")) {
            File localAppData = Optional.ofNullable(System.getenv("LOCALAPPDATA"))
                    .map(File::new)
                    .orElse(new File(home, "AppData/Local"));
            return new File(localAppData, APPLICATION_FOLDER_NAME);
        }
        if (os.startsWith("mac")) {
            return new File(home, "Library/Application Support/" + APPLICATION_FOLDER_NAME);
        }
        File dataHome = Optional.ofNullable(System.getenv("XDG_DATA_HOME"))
                .map(File::new)
                .orElse(new File(home, ".local/share"));
        return new File(dataHome, APPLICATION_FOLDER_NAME);
    }

    private Optional<File> getExplicitDataFolder() {
        return Optional.ofNullable(System.getProperty(PROPERTY_DATA_FOLDER))
                .filter(value -> !value.isBlank())
                .or(() -> Optional.ofNullable(System.getenv(ENV_DATA_FOLDER))
                        .filter(value -> !value.isBlank()))
                .map(File::new)
                .map(File::getAbsoluteFile)
                .map(MpmDataFolder::normalize);
    }

    /**
     * Remove the {@code ..} and {@code .} segments of a path, so the folders are readable in the menu and in
     * the logs, even when {@code MDL_FOLDER} is a relative path such as {@code ../../devices-library}.
     */
    private File normalize(File file) {
        return file.toPath()
                .normalize()
                .toFile();
    }

    /**
     * The class path is a plain file system path for the JVM: the JAR of the installation started by the
     * launcher of the installer, or {@code target/classes} in the IDE. The code source URL is not used
     * because Spring Boot 4 nests the classes behind {@code jar:nested:} URLs.
     */
    private Optional<File> getClassPathFolder() {
        String classPath = System.getProperty("java.class.path", "");
        for (String entry : classPath.split(File.pathSeparator)) {
            if (entry.isBlank()) {
                continue;
            }
            File file = new File(entry);
            if (file.isFile()) {
                return Optional.ofNullable(file.getParentFile());
            }
            if (file.isDirectory()) {
                return Optional.of(folderOfClassesRoot(file));
            }
        }
        return Optional.empty();
    }

    /**
     * @return the module folder when {@code folder} is a sub-directory of {@code target}, which is the class
     * path entry of an IDE run ({@code target/classes}) and of a surefire run ({@code target/test-classes})
     */
    private File folderOfClassesRoot(File folder) {
        File parent = folder.getParentFile();
        if (parent != null && "target".equals(parent.getName())) {
            return parent.getParentFile();
        }
        return folder;
    }

    private Optional<File> getExplicitDeviceLibraryFolder() {
        return Optional.ofNullable(System.getenv(MidiDeviceLibrary.ENV_MDL_FOLDER))
                .filter(value -> !value.isBlank())
                .map(File::new)
                .map(File::getAbsoluteFile)
                .map(MpmDataFolder::normalize);
    }

    private boolean isPackaged() {
        return Boolean.parseBoolean(System.getProperty(PROPERTY_PACKAGED, "false"));
    }
}
