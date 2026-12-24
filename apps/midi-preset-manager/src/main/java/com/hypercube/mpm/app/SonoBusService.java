package com.hypercube.mpm.app;

import com.hypercube.mpm.config.MpmFolders;
import com.hypercube.mpm.config.SonoBusLaunchSettings;
import jakarta.annotation.PreDestroy;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.File;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

/**
 * Launch and stop the official SonoBus application with the MPM session configuration.
 * <p>SonoBus is launched headless by default, loading the generated setup file (local UDP port)
 * and connecting immediately to the configured group with the session password.</p>
 */
@Slf4j
@Service
public class SonoBusService {
    public static final String INSTALL_URL = "https://sonobus.net";
    private final SonoBusSetupBuilder setupBuilder;
    private final SonoBusUserSettings userSettings;
    /**
     * True for the client-side SonoBus process, false for the server-side one. It only selects
     * the log file.
     */
    private final boolean clientMode;

    @Autowired
    public SonoBusService(SonoBusSetupBuilder setupBuilder, SonoBusUserSettings userSettings) {
        this(setupBuilder, userSettings, false);
    }

    public SonoBusService(SonoBusSetupBuilder setupBuilder, SonoBusUserSettings userSettings, boolean clientMode) {
        this.setupBuilder = setupBuilder;
        this.userSettings = userSettings;
        this.clientMode = clientMode;
    }
    private volatile Process process;
    private volatile String lastError;
    private volatile long logOffset;
    private final List<Consumer<Integer>> exitListeners = new CopyOnWriteArrayList<>();

    /**
     * Register a listener called when the SonoBus process exits on its own (crash or user close),
     * not when MPM stops it explicitly. The listener receives the process exit code.
     */
    public void addExitListener(Consumer<Integer> listener) {
        if (listener != null) {
            exitListeners.add(listener);
        }
    }

    /**
     * Start SonoBus if it is not already running.
     *
     * @throws IllegalStateException when the executable is missing or SonoBus exits immediately
     */
    public synchronized void start(SonoBusLaunchSettings settings) {
        if (isRunning()) {
            return;
        }
        File executable = resolveExecutable(settings)
                .orElseThrow(() -> {
                    String message = "SonoBus executable not found. Install SonoBus from " + INSTALL_URL
                            + " or locate SonoBus.exe manually in the settings.";
                    lastError = message;
                    return new SonoBusNotFoundException(message);
                });
        boolean alignUserSettings = !settings.isSonoBusHeadless();
        try {
            if (alignUserSettings) {
                userSettings.alignUdpPort(settings.getSonoBusUdpPort());
            }
            File setupFile = setupBuilder.buildSetupFile(settings);
            List<String> command = buildCommand(executable, setupFile, settings);
            log.info("Starting SonoBus: {}", String.join(" ", command));
            File logFile = getSonoBusLogFile();
            if (logFile.getParentFile() != null) {
                Files.createDirectories(logFile.getParentFile()
                        .toPath());
            }
            logOffset = logFile.isFile() ? logFile.length() : 0;
            ProcessBuilder builder = new ProcessBuilder(command);
            builder.directory(MpmFolders.getDataFolder());
            builder.redirectErrorStream(true);
            builder.redirectOutput(ProcessBuilder.Redirect.appendTo(logFile));
            Process started = builder.start();
            process = started;
            lastError = null;
            started.onExit()
                    .thenRun(() -> onProcessExit(started));
            boolean alive = !started.waitFor(500, TimeUnit.MILLISECONDS) && started.isAlive();
            if (alive) {
                log.info("SonoBus started (pid {})", started.pid());
                return;
            }
            int exitCode = started.isAlive() ? -1 : started.exitValue();
            String message = "SonoBus exited immediately (exit code %d). See %s".formatted(exitCode, logFile.getAbsolutePath());
            lastError = message;
            process = null;
            if (alignUserSettings) {
                userSettings.restore();
            }
            throw new IllegalStateException(message);
        } catch (IOException e) {
            String message = "Unable to start SonoBus: " + e.getMessage();
            lastError = message;
            process = null;
            if (alignUserSettings) {
                userSettings.restore();
            }
            throw new IllegalStateException(message, e);
        } catch (InterruptedException e) {
            Thread.currentThread()
                    .interrupt();
            stop();
            throw new IllegalStateException("Interrupted while starting SonoBus", e);
        } catch (RuntimeException e) {
            if (alignUserSettings) {
                userSettings.restore();
            }
            throw e;
        }
    }

    /**
     * Restart SonoBus with the new settings when it is currently running.
     */
    public synchronized void restartIfRunning(SonoBusLaunchSettings settings) {
        if (!isRunning()) {
            return;
        }
        stop();
        start(settings);
    }

    public synchronized void stop() {
        Process current = process;
        process = null;
        if (current == null) {
            return;
        }
        log.info("Stopping SonoBus (pid {})", current.pid());
        current.destroy();
        try {
            if (!current.waitFor(3, TimeUnit.SECONDS)) {
                current.destroyForcibly();
                current.waitFor(3, TimeUnit.SECONDS);
            }
        } catch (InterruptedException e) {
            Thread.currentThread()
                    .interrupt();
            current.destroyForcibly();
        } finally {
            userSettings.restore();
        }
    }

    public boolean isRunning() {
        Process current = process;
        return current != null && current.isAlive();
    }

    public Long getPid() {
        Process current = process;
        return current != null && current.isAlive() ? current.pid() : null;
    }

    public String getLastError() {
        String error = lastError;
        if (error != null) {
            return error;
        }
        return findErrorInLog();
    }

    /**
     * Detect the asynchronous errors printed by SonoBus when it cannot join the group (for
     * instance when the group already exists on the public server with another password) or
     * cannot bind its UDP port. These errors happen after the process has started, so they
     * cannot be returned by {@link #start(SonoBusLaunchSettings)}.
     */
    private String findErrorInLog() {
        File logFile = getSonoBusLogFile();
        if (!logFile.isFile() || logFile.length() <= logOffset) {
            return null;
        }
        try (RandomAccessFile file = new RandomAccessFile(logFile, "r")) {
            long start = Math.min(logOffset, file.length());
            int length = (int) Math.min(file.length() - start, 65536);
            if (length <= 0) {
                return null;
            }
            file.seek(start);
            byte[] bytes = new byte[length];
            file.readFully(bytes);
            String appended = new String(bytes, StandardCharsets.UTF_8);
            String detected = null;
            for (String line : appended.split("\\R")) {
                String trimmed = line.trim();
                if (trimmed.contains("couldn't join group")
                        || trimmed.contains("couldn't connect")
                        || trimmed.contains("couldn't bind UDP socket")
                        || trimmed.contains("Connect failed")) {
                    detected = trimmed;
                }
            }
            return detected;
        } catch (IOException e) {
            return null;
        }
    }

    private File getSonoBusLogFile() {
        return clientMode ? MpmFolders.getSonoBusClientLogFile() : MpmFolders.getSonoBusServerLogFile();
    }

    private void onProcessExit(Process exited) {
        boolean unexpected = process == exited;
        if (unexpected) {
            process = null;
        }
        int code = exited.isAlive() ? -1 : exited.exitValue();
        if (unexpected) {
            userSettings.restore();
            lastError = "SonoBus exited unexpectedly (exit code %d)".formatted(code);
            log.warn("SonoBus process exited unexpectedly (exit code {})", code);
            exitListeners.forEach(listener -> {
                try {
                    listener.accept(code);
                } catch (RuntimeException e) {
                    log.warn("SonoBus exit listener failed", e);
                }
            });
        } else {
            log.info("SonoBus process stopped (exit code {})", code);
        }
    }

    private List<String> buildCommand(File executable, File setupFile, SonoBusLaunchSettings settings) {
        List<String> command = new ArrayList<>();
        command.add(executable.getAbsolutePath());
        if (settings.isSonoBusHeadless()) {
            command.add("-q");
        }
        command.add("-l");
        command.add(setupFile.getAbsolutePath());
        command.add("-c");
        command.add(settings.getSonoBusServer());
        command.add("-n");
        command.add(settings.getSonoBusUsername());
        command.add("-g");
        command.add(settings.getSessionName());
        if (settings.getPassword() != null && !settings.getPassword()
                .isEmpty()) {
            command.add("-p");
            command.add(settings.getPassword());
        }
        return command;
    }

    public static Optional<File> resolveExecutable(SonoBusLaunchSettings settings) {
        String configured = settings.getSonoBusExecutable();
        if (configured != null && !configured.isBlank()) {
            File file = new File(configured.trim());
            if (file.isFile()) {
                return Optional.of(file);
            }
            if (file.isDirectory()) {
                return executableNameCandidates().stream()
                        .map(name -> new File(file, name))
                        .filter(File::isFile)
                        .findFirst();
            }
        }
        java.util.Optional<File> knownPath = executableCandidates().stream()
                .filter(File::isFile)
                .findFirst();
        if (knownPath.isPresent()) {
            return knownPath;
        }
        // Also look in the PATH environment variable, in case SonoBus was installed elsewhere.
        String pathVariable = System.getenv("PATH");
        if (pathVariable != null) {
            for (String entry : pathVariable.split(java.io.File.pathSeparator)) {
                if (entry.isBlank()) {
                    continue;
                }
                File folder = new File(entry);
                for (String name : executableNameCandidates()) {
                    File candidate = new File(folder, name);
                    if (candidate.isFile()) {
                        return java.util.Optional.of(candidate);
                    }
                }
            }
        }
        return java.util.Optional.empty();
    }

    private static List<String> executableNameCandidates() {
        String os = System.getProperty("os.name", "")
                .toLowerCase(Locale.ROOT);
        if (os.contains("win")) {
            return List.of("SonoBus.exe");
        }
        if (os.contains("mac")) {
            return List.of("SonoBus");
        }
        return List.of("sonobus", "SonoBus");
    }

    private static List<File> executableCandidates() {
        List<File> candidates = new ArrayList<>();
        String os = System.getProperty("os.name", "")
                .toLowerCase(Locale.ROOT);
        String home = System.getProperty("user.home", ".");
        if (os.contains("win")) {
            String programFiles = Optional.ofNullable(System.getenv("ProgramFiles"))
                    .orElse("C:\\Program Files");
            String programFilesX86 = Optional.ofNullable(System.getenv("ProgramFiles(x86)"))
                    .orElse("C:\\Program Files (x86)");
            String localAppData = Optional.ofNullable(System.getenv("LOCALAPPDATA"))
                    .orElse(home + "\\AppData\\Local");
            candidates.add(new File(programFiles, "SonoBus/SonoBus.exe"));
            candidates.add(new File(programFilesX86, "SonoBus/SonoBus.exe"));
            candidates.add(new File(localAppData, "Programs/SonoBus/SonoBus.exe"));
        } else if (os.contains("mac")) {
            candidates.add(new File("/Applications/SonoBus.app/Contents/MacOS/SonoBus"));
            candidates.add(new File(home, "Applications/SonoBus.app/Contents/MacOS/SonoBus"));
        } else {
            candidates.add(new File("/usr/bin/sonobus"));
            candidates.add(new File("/usr/local/bin/sonobus"));
            candidates.add(new File("/snap/bin/sonobus"));
            candidates.add(new File(home, ".local/bin/sonobus"));
        }
        return candidates;
    }

    @PreDestroy
    void shutdown() {
        stop();
    }
}
