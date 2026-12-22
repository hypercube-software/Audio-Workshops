package com.hypercube.mpm.app;

import com.hypercube.workshop.midiworkshop.api.thread.CancelNotifier;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Enumeration;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.CancellationException;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DeviceLibraryBackupServiceTest {
    @TempDir
    Path tempDir;

    private final DeviceLibraryBackupService service = new DeviceLibraryBackupService();

    @Test
    void backsUpOnlyUserFilesAndPatchDirectories() throws IOException {
        Path library = createLibrary();
        List<Integer> progress = new java.util.ArrayList<>();
        List<String> entries = new java.util.ArrayList<>();

        File backup = service.backup(library.toFile(), (current, total, entryName) -> {
            progress.add(current);
            if (!entryName.isEmpty()) {
                entries.add(entryName);
            }
        }, null);

        assertEquals(library.getParent()
                .toFile(), backup.getParentFile());
        assertTrue(backup.getName()
                .startsWith("devices-library-backup-"));
        assertTrue(backup.getName()
                .endsWith(".zip"));
        assertEquals(List.of(0, 1, 2, 3), progress);
        assertEquals(3, entries.size());

        Set<String> actual = new TreeSet<>();
        try (ZipFile zip = new ZipFile(backup)) {
            Enumeration<? extends ZipEntry> zipEntries = zip.entries();
            while (zipEntries.hasMoreElements()) {
                actual.add(zipEntries.nextElement()
                        .getName());
            }
            assertEquals("deviceName: DS-330", new String(zip.getInputStream(zip.getEntry("devices-library/Roland/DS-330-user.yml"))
                    .readAllBytes()));
            assertEquals("sysex", new String(zip.getInputStream(zip.getEntry("devices-library/Roland/DS-330/Patch/User/Bass.syx"))
                    .readAllBytes()));
            assertEquals("user device", new String(zip.getInputStream(zip.getEntry("devices-library/Roland/Raw-user.yml"))
                    .readAllBytes()));
        }
        assertEquals(Set.of(
                "devices-library/Roland/DS-330-user.yml",
                "devices-library/Roland/DS-330/Patch/User/Bass.syx",
                "devices-library/Roland/Raw-user.yml"), actual);
    }

    @Test
    void createsAUniqueArchiveWhenRunTwiceInTheSameSecond() {
        Path library = createLibrary();

        File first = service.backup(library.toFile(), null, null);
        File second = service.backup(library.toFile(), null, null);

        assertTrue(first.exists());
        assertTrue(second.exists());
        assertFalse(first.equals(second));
    }

    @Test
    void cancellationRemovesTheIncompleteArchive() throws IOException {
        Path library = createLibrary();
        CancelNotifier cancelled = new CancelNotifier();
        cancelled.cancel();

        assertThrows(CancellationException.class, () -> service.backup(library.toFile(), null, cancelled));

        try (var files = Files.list(library.getParent())) {
            assertTrue(files.noneMatch(path -> path.getFileName()
                    .toString()
                    .startsWith("devices-library-backup-")));
        }
    }

    private Path createLibrary() {
        Path library = tempDir.resolve("devices-library");
        try {
            write(library.resolve("Template.yml"), "deviceName: Template");
            write(library.resolve("Roland/DS-330.yml"), "deviceName: DS-330");
            write(library.resolve("Roland/DS-330-presets.yml"), "presets");
            write(library.resolve("Roland/DS-330-user.yml"), "deviceName: DS-330");
            write(library.resolve("Roland/Raw-user.yml"), "user device");
            write(library.resolve("Roland/DS-330/Patch/User/Bass.syx"), "sysex");
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
        return library;
    }

    private void write(Path file, String content) throws IOException {
        Files.createDirectories(file.getParent());
        Files.writeString(file, content);
    }
}
