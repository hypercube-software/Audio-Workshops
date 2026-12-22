package com.hypercube.mpm.app;

import com.hypercube.mpm.javafx.error.ApplicationError;
import com.hypercube.workshop.midiworkshop.api.thread.CancelNotifier;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.FileTime;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * Back up the files owned by the end user in the MIDI device library.
 * <p>Factory definitions (any {@code .yml}/{@code .yaml} file that is not a {@code -user.yml} or
 * {@code -user.yaml} override) are omitted. User overrides and all non-definition files, including
 * the patch directories (sysex files), are archived under a {@code devices-library/} root so the
 * archive can be extracted next to the library folder.</p>
 */
@Slf4j
@Service
public class DeviceLibraryBackupService {
    private static final DateTimeFormatter TIMESTAMP_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss");

    @FunctionalInterface
    public interface ProgressListener {
        void onProgress(int current, int total, String entryName);
    }

    /**
     * Create a timestamped zip archive next to the device library folder.
     */
    public File backup(File libraryFolder, ProgressListener listener, CancelNotifier cancelNotifier) {
        if (libraryFolder == null || !libraryFolder.isDirectory()) {
            throw new ApplicationError("Device library folder not found: " + libraryFolder);
        }
        Path root = libraryFolder.toPath()
                .toAbsolutePath()
                .normalize();
        List<Path> files = collectUserFiles(root);
        Path parent = root.getParent();
        if (parent == null) {
            throw new ApplicationError("Unable to resolve the parent folder of the device library: " + root);
        }
        Path zipPath = uniqueBackupPath(parent, root.getFileName()
                .toString());
        Path temporaryZip = zipPath.resolveSibling(zipPath.getFileName() + ".tmp");
        try {
            createZip(root, files, temporaryZip, listener, cancelNotifier);
            Files.move(temporaryZip, zipPath, StandardCopyOption.REPLACE_EXISTING);
            log.info("Device library backup created: {} ({} files)", zipPath, files.size());
            return zipPath.toFile();
        } catch (IOException e) {
            throw new ApplicationError("Unable to create the device library backup " + zipPath, e);
        } finally {
            try {
                Files.deleteIfExists(temporaryZip);
            } catch (IOException e) {
                log.warn("Unable to delete temporary backup file {}", temporaryZip, e);
            }
        }
    }

    private List<Path> collectUserFiles(Path root) {
        try (var paths = Files.walk(root)) {
            return paths.filter(Files::isRegularFile)
                    .filter(this::isUserFile)
                    .sorted(Comparator.comparing(path -> root.relativize(path)
                            .toString()))
                    .toList();
        } catch (IOException e) {
            throw new ApplicationError("Unable to scan the device library " + root, e);
        }
    }

    boolean isUserFile(Path path) {
        String fileName = path.getFileName()
                .toString()
                .toLowerCase(Locale.ROOT);
        if (fileName.endsWith("-user.yml") || fileName.endsWith("-user.yaml")) {
            return true;
        }
        return !fileName.endsWith(".yml") && !fileName.endsWith(".yaml");
    }

    private Path uniqueBackupPath(Path parent, String libraryName) {
        String baseName = libraryName + "-backup-" + LocalDateTime.now()
                .format(TIMESTAMP_FORMAT);
        Path candidate = parent.resolve(baseName + ".zip");
        int suffix = 2;
        while (Files.exists(candidate)) {
            candidate = parent.resolve(baseName + "-" + suffix++ + ".zip");
        }
        return candidate;
    }

    private void createZip(Path root, List<Path> files, Path zipPath, ProgressListener listener,
                           CancelNotifier cancelNotifier) throws IOException {
        String rootEntryName = root.getFileName()
                .toString();
        try (OutputStream stream = Files.newOutputStream(zipPath);
             ZipOutputStream zip = new ZipOutputStream(stream, StandardCharsets.UTF_8)) {
            if (listener != null) {
                listener.onProgress(0, files.size(), "");
            }
            for (int index = 0; index < files.size(); index++) {
                if (cancelNotifier != null) {
                    cancelNotifier.checkIfShouldStop();
                }
                Path file = files.get(index);
                String relativePath = root.relativize(file)
                        .toString()
                        .replace('\\', '/');
                String entryName = rootEntryName + "/" + relativePath;
                ZipEntry entry = new ZipEntry(entryName);
                FileTime lastModified = Files.getLastModifiedTime(file);
                entry.setLastModifiedTime(lastModified);
                zip.putNextEntry(entry);
                try (InputStream input = Files.newInputStream(file)) {
                    input.transferTo(zip);
                }
                zip.closeEntry();
                if (listener != null) {
                    listener.onProgress(index + 1, files.size(), entryName);
                }
            }
        }
    }
}
