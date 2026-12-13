package com.hypercube.mpm.config;

import com.hypercube.mpm.MidiPresetManagerApplication;
import com.hypercube.workshop.midiworkshop.api.config.ConfigHelper;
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
import java.util.Locale;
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
 * <p>Resolution order for the data folder:</p>
 * <ol>
 *     <li>system property {@code mpm-data-folder}</li>
 *     <li>environment variable {@code MPM_DATA_FOLDER}</li>
 *     <li>per-user data folder when {@code -Dmpm-packaged=true}, the application folder otherwise</li>
 * </ol>
 *
 * <p>The device library is resolved, in that order, from the environment variable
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
    public static final String PROPERTY_DATA_FOLDER = "mpm-data-folder";
    public static final String ENV_DATA_FOLDER = "MPM_DATA_FOLDER";
    /**
     * Set by the installers of the application. It switches the data folder to the per-user folder of the OS.
     */
    public static final String PROPERTY_PACKAGED = "mpm-packaged";
    public static final String DEVICES_LIBRARY_FOLDER = "devices-library";
    public static final String FAVORITES_FILE = "favorite-patches.yaml";
    public static final String CONFIG_FILE = "mpm-config.yml";
    public static final String LOG_FILE = "MidiPresetManager.log";
    public static final String APPLICATION_FOLDER_NAME = "MidiPresetManager";
    /**
     * Files owned by the end user: they are never copied from the seed library.
     */
    private static final List<String> USER_FILE_SUFFIXES = List.of("-user.yml", "-user.yaml", ".syx");

    /**
     * @return the folder holding the user settings: favorites, project configuration and logs
     */
    public File getDataFolder() {
        return getExplicitDataFolder().orElseGet(() -> isPackaged() ? getPlatformDataFolder() : getCodeSourceFolder());
    }

    public File getFavoritesFile() {
        return new File(getDataFolder(), FAVORITES_FILE);
    }

    public File getConfigFile() {
        return new File(getDataFolder(), CONFIG_FILE);
    }

    public File getLogFile() {
        return new File(getDataFolder(), LOG_FILE);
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

    private Optional<File> getExplicitDataFolder() {
        return Optional.ofNullable(System.getProperty(PROPERTY_DATA_FOLDER))
                .filter(value -> !value.isBlank())
                .or(() -> Optional.ofNullable(System.getenv(ENV_DATA_FOLDER))
                        .filter(value -> !value.isBlank()))
                .map(File::new)
                .map(File::getAbsoluteFile)
                .map(MpmFolders::normalize);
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
                .map(MpmFolders::normalize);
    }

    private boolean isPackaged() {
        return Boolean.parseBoolean(System.getProperty(PROPERTY_PACKAGED, "false"));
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
