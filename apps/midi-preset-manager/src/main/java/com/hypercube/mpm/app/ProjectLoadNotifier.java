package com.hypercube.mpm.app;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * Notify the main window when another project configuration has been loaded, so it can restore
 * its routing selection from the new project.
 */
@Slf4j
@Service
public class ProjectLoadNotifier {
    private volatile Runnable listener;

    public void setListener(Runnable listener) {
        this.listener = listener;
    }

    public void projectLoaded() {
        Runnable current = listener;
        if (current == null) {
            log.warn("No main window registered to restore the project routing");
            return;
        }
        current.run();
    }
}
