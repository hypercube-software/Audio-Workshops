package com.hypercube.mpm.app;

import lombok.experimental.UtilityClass;
import lombok.extern.slf4j.Slf4j;

import java.awt.Desktop;
import java.io.File;
import java.io.IOException;
import java.util.List;
import java.util.Locale;

/**
 * Open a folder in the file manager of the operating system (Explorer, Finder, ...).
 * <p>The command of the OS is used first: it is deterministic, and the AWT desktop API is not always
 * available in an IDE run of the application. The desktop API is only a fallback.</p>
 */
@Slf4j
@UtilityClass
public class FolderOpener {
    /**
     * @param folder an existing folder
     * @return {@code false} when the folder does not exist or when the platform cannot open it, so the caller
     * can display the path to the user
     */
    public boolean open(File folder) {
        File normalizedFolder = folder.toPath()
                .normalize()
                .toFile();
        if (!normalizedFolder.isDirectory()) {
            log.warn("Unable to open the folder, it does not exist: {}", normalizedFolder.getAbsolutePath());
            return false;
        }
        if (openWithSystemCommand(normalizedFolder)) {
            return true;
        }
        return openWithDesktopApi(normalizedFolder);
    }

    private boolean openWithSystemCommand(File folder) {
        String os = System.getProperty("os.name", "")
                .toLowerCase(Locale.ROOT);
        List<String> command = os.startsWith("windows")
                ? List.of("explorer.exe", folder.getAbsolutePath())
                : os.startsWith("mac")
                ? List.of("open", folder.getAbsolutePath())
                : List.of("xdg-open", folder.getAbsolutePath());
        try {
            new ProcessBuilder(command).start();
            return true;
        } catch (IOException e) {
            log.warn("Unable to open {} with {}", folder.getAbsolutePath(), command.getFirst(), e);
            return false;
        }
    }

    private boolean openWithDesktopApi(File folder) {
        try {
            if (!Desktop.isDesktopSupported()) {
                log.warn("The desktop API is not supported, unable to open {}", folder.getAbsolutePath());
                return false;
            }
            Desktop desktop = Desktop.getDesktop();
            if (!desktop.isSupported(Desktop.Action.OPEN)) {
                log.warn("The platform cannot open a folder, unable to open {}", folder.getAbsolutePath());
                return false;
            }
            desktop.open(folder);
            return true;
        } catch (IOException | UnsupportedOperationException | SecurityException e) {
            log.error("Unable to open {}", folder.getAbsolutePath(), e);
            return false;
        }
    }
}
