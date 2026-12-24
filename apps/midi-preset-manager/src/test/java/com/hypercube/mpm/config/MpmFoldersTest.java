package com.hypercube.mpm.config;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MpmFoldersTest {
    @TempDir
    Path tempDir;

    @AfterEach
    void cleanSystemProperties() {
        System.clearProperty(MpmFolders.PROPERTY_DATA_FOLDER);
        System.clearProperty(MpmFolders.PROPERTY_PACKAGED);
    }

    @Test
    void dataFolderIsTheModuleFolderWithoutOverride() {
        // GIVEN: neither the system property nor the packaged flag is set (IDE and portable archive)

        // WHEN
        File dataFolder = MpmFolders.getDataFolder();

        // THEN: the folders stay where they always were
        assertEquals(MpmFolders.getCodeSourceFolder(), dataFolder);
        assertEquals(new File(dataFolder, MpmFolders.DEVICES_LIBRARY_FOLDER), MpmFolders.getDeviceLibraryFolder());
    }

    @Test
    void explicitDataFolderHoldsFavoritesConfigLogAndLibrary() {
        // GIVEN: a data folder given on the command line
        Path dataFolder = tempDir.resolve("data");
        System.setProperty(MpmFolders.PROPERTY_DATA_FOLDER, dataFolder.toString());

        // WHEN / THEN
        assertEquals(dataFolder.toFile(), MpmFolders.getDataFolder());
        assertEquals(dataFolder.resolve(MpmFolders.FAVORITES_FILE)
                .toFile(), MpmFolders.getFavoritesFile());
        assertEquals(dataFolder.resolve(MpmFolders.CONFIG_FILE)
                .toFile(), MpmFolders.getConfigFile());
        assertEquals(dataFolder.resolve(MpmFolders.LOGS_FOLDER)
                .resolve(MpmFolders.LOG_FILE)
                .toFile(), MpmFolders.getLogFile());
        assertEquals(dataFolder.resolve(MpmFolders.LOGS_FOLDER)
                .resolve(MpmFolders.SONOBUS_SERVER_LOG_FILE)
                .toFile(), MpmFolders.getSonoBusServerLogFile());
        assertEquals(dataFolder.resolve(MpmFolders.LOGS_FOLDER)
                .resolve(MpmFolders.SONOBUS_CLIENT_LOG_FILE)
                .toFile(), MpmFolders.getSonoBusClientLogFile());
        assertEquals(dataFolder.resolve(MpmFolders.NETWORKING_FOLDER)
                .resolve(MpmFolders.REMOTE_ACCESS_FILE)
                .toFile(), MpmFolders.getRemoteAccessFile());
        assertEquals(dataFolder.resolve(MpmFolders.NETWORKING_FOLDER)
                .resolve(MpmFolders.SONOBUS_SERVER_SETUP_FILE)
                .toFile(), MpmFolders.getSonoBusServerSetupFile());
        assertEquals(dataFolder.resolve(MpmFolders.NETWORKING_FOLDER)
                .resolve(MpmFolders.SONOBUS_CLIENT_SETUP_FILE)
                .toFile(), MpmFolders.getSonoBusClientSetupFile());
        assertEquals(dataFolder.resolve(MpmFolders.NETWORKING_FOLDER)
                .resolve(MpmFolders.SONOBUS_USER_SETTINGS_BACKUP_FILE)
                .toFile(), MpmFolders.getSonoBusUserSettingsBackupFile());
        assertEquals(dataFolder.resolve(MpmFolders.DEVICES_LIBRARY_FOLDER)
                .toFile(), MpmFolders.getDeviceLibraryFolder());
    }

    @Test
    void relativeSegmentsAreRemovedFromTheExplicitFolder() {
        // GIVEN: a data folder written with "..", as a run configuration can do
        System.setProperty(MpmFolders.PROPERTY_DATA_FOLDER, tempDir.resolve("x")
                .resolve("..")
                .resolve("data")
                .toString());

        // WHEN / THEN
        assertEquals(tempDir.resolve("data")
                .toFile(), MpmFolders.getDataFolder());
    }

    @Test
    void packagedApplicationUsesThePlatformDataFolder() {
        // GIVEN: the launcher of the installer
        System.setProperty(MpmFolders.PROPERTY_PACKAGED, "true");

        // WHEN
        File dataFolder = MpmFolders.getDataFolder();

        // THEN: the settings leave the read-only program folder
        assertEquals(MpmFolders.getPlatformDataFolder(), dataFolder);
        assertEquals(MpmFolders.APPLICATION_FOLDER_NAME, dataFolder.getName());
    }

    @Test
    void codeSourceFolderIsTheFolderHoldingTheClasses() {
        // GIVEN: the tests run from target/test-classes, like the IDE runs from target/classes

        // WHEN
        File codeSourceFolder = MpmFolders.getCodeSourceFolder();

        // THEN: the seed library is looked for in the module folder, not in target
        assertEquals(MpmFolders.getApplicationFolder(), codeSourceFolder);
    }

    @Test
    void deviceLibraryCopySkipsTheFilesOwnedByTheUser() throws IOException {
        // GIVEN: a seed library with a definition, a user override and a patch
        Path seed = tempDir.resolve("seed");
        Files.createDirectories(seed.resolve("Roland/DS-330/Patch"));
        Files.writeString(seed.resolve("Roland/DS-330.yml"), "deviceName: DS-330");
        Files.writeString(seed.resolve("Roland/DS-330-user.yml"), "inputMidiDevice: null");
        Files.write(seed.resolve("Roland/DS-330/Patch/Piano.syx"), new byte[]{0x01});

        // WHEN
        Path library = tempDir.resolve("data/devices-library");
        int copiedFiles = MpmFolders.copyMissingFiles(seed, library);

        // THEN: only the definition is copied
        assertEquals(1, copiedFiles);
        assertEquals("deviceName: DS-330", Files.readString(library.resolve("Roland/DS-330.yml")));
        assertFalse(Files.exists(library.resolve("Roland/DS-330-user.yml")));
        assertFalse(Files.exists(library.resolve("Roland/DS-330/Patch/Piano.syx")));
    }

    @Test
    void deviceLibraryCopyKeepsTheExistingFilesOfTheUser() throws IOException {
        // GIVEN: a device edited by the user and a new device shipped by an upgrade
        Path seed = tempDir.resolve("seed");
        Files.createDirectories(seed.resolve("Roland"));
        Files.writeString(seed.resolve("Roland/DS-330.yml"), "deviceName: DS-330");
        Files.writeString(seed.resolve("Roland/New.yml"), "deviceName: New");
        Path library = tempDir.resolve("data/devices-library");
        Files.createDirectories(library.resolve("Roland"));
        Files.writeString(library.resolve("Roland/DS-330.yml"), "deviceName: DS-330, user edit");

        // WHEN
        int copiedFiles = MpmFolders.copyMissingFiles(seed, library);

        // THEN: the user edit is preserved and the upgrade brings the new device
        assertEquals(1, copiedFiles);
        assertEquals("deviceName: DS-330, user edit", Files.readString(library.resolve("Roland/DS-330.yml")));
        assertTrue(Files.exists(library.resolve("Roland/New.yml")));

        // WHEN: the same version runs again
        int copiedAgain = MpmFolders.copyMissingFiles(seed, library);

        // THEN: nothing is copied twice
        assertEquals(0, copiedAgain);
    }
}
