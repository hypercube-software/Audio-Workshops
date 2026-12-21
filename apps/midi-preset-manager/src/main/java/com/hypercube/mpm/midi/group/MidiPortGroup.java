package com.hypercube.mpm.midi.group;

import com.hypercube.mpm.config.ConfigurationService;
import com.hypercube.mpm.config.ProjectConfiguration;
import com.hypercube.workshop.midiworkshop.api.errors.MidiError;
import com.hypercube.workshop.midiworkshop.api.ports.AbstractMidiDevice;
import com.hypercube.workshop.midiworkshop.api.sysex.library.device.MidiDeviceDefinition;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.function.Consumer;
import java.util.stream.Collectors;

@Slf4j
@RequiredArgsConstructor
public abstract class MidiPortGroup<T extends AbstractMidiDevice> {
    private final ConfigurationService configurationService;
    private final String groupName;
    private final Consumer<T> openCallback;
    private final Consumer<MidiDeviceDefinition> closeCallback;

    /**
     * Used to protect the access of the list {@link #midiPorts} in a threadsafe way
     */
    private final Object portListGuardian = new Object();
    /**
     * MIDI ports
     */
    protected List<T> midiPorts = new ArrayList<>();
    @Getter
    private boolean muted;
    /**
     * List of ports given by the GUI (device names, or ports names)
     */
    private List<String> deviceOrPortNames = new ArrayList<>();

    public void changePorts(List<String> deviceOrPortNames) {
        closePorts();
        this.deviceOrPortNames = new ArrayList<>(deviceOrPortNames); // make it read/write
        openPorts();
    }

    public void mute(String device, boolean mute) {
        if (this.deviceOrPortNames.contains(device)) {
            muted = mute;
        }
    }

    public void forEach(Consumer<T> midiPortConsumer) {
        if (!muted) {
            synchronized (portListGuardian) {
                midiPorts.forEach(midiPortConsumer);
            }
        }
    }

    public void restart() {
        List<String> backupNames = new ArrayList<>(deviceOrPortNames);
        closePorts();
        deviceOrPortNames = backupNames;
        openPorts();
    }

    /**
     * Rebind the selected ports to the current port instances after a MIDI port scan.
     * Unchanged port instances stay open, removed ports are closed and newly available ports are
     * opened. The selected names are preserved for the next scan.
     */
    public void reconcilePorts() {
        var cfg = getCfg();
        synchronized (portListGuardian) {
            List<T> desiredPorts = resolvePortNames(cfg).stream()
                    .map(this::getPort)
                    .flatMap(Optional::stream)
                    .collect(Collectors.toList());
            List<T> removedPorts = midiPorts.stream()
                    .filter(port -> desiredPorts.stream()
                            .noneMatch(desired -> desired == port))
                    .toList();
            List<T> addedPorts = desiredPorts.stream()
                    .filter(port -> midiPorts.stream()
                            .noneMatch(current -> current == port))
                    .toList();
            closePortsConcurrently(removedPorts);
            midiPorts = desiredPorts;
            for (T midiPort : addedPorts) {
                if (openCallback != null) {
                    openCallback.accept(midiPort);
                }
            }
            openPortsConcurrently(addedPorts);
        }
    }

    /**
     * Re-run the open callback for the already open ports, for instance to rebuild the secondary
     * transformers after the routing sources have been recreated.
     */
    public void reapplyCallbacks() {
        if (openCallback == null) {
            return;
        }
        synchronized (portListGuardian) {
            midiPorts.forEach(openCallback);
        }
    }

    public void closePorts() {
        var cfg = getCfg();
        if (closeCallback != null) {
            getMidiDeviceDefinitions(cfg)
                    .forEach(closeCallback);
        }
        synchronized (portListGuardian) {
            closePortsConcurrently(midiPorts);
            midiPorts.clear();
        }
        deviceOrPortNames.clear();
    }

    private void closePortsConcurrently(List<T> portsToClose) {
        if (portsToClose.isEmpty()) {
            return;
        }
        // Closing a Java Sound input can block, so release independent ports concurrently.
        try (ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor()) {
            var futures = portsToClose.stream()
                    .map(midiPort -> executor.submit(() -> {
                        try {
                            log.info("Close {} port: '{}'", groupName, midiPort.getName());
                            midiPort.close();
                        } catch (MidiError e) {
                            log.warn("Unable to close {} port: '{}'", groupName, midiPort.getName());
                        }
                    }))
                    .toList();
            awaitAll(futures, "close");
        }
    }

    protected abstract Optional<T> getPort(String name);

    protected abstract String getPort(MidiDeviceDefinition device);

    protected ProjectConfiguration getCfg() {
        return configurationService.getProjectConfiguration();
    }

    private void openPorts() {
        var cfg = getCfg();

        synchronized (portListGuardian) {
            midiPorts = resolvePortNames(cfg).stream()
                    .map(this::getPort)
                    .flatMap(Optional::stream)
                    .collect(Collectors.toList());

            for (T midiPort : midiPorts) {
                if (openCallback != null) {
                    openCallback.accept(midiPort);
                }
            }
            openPortsConcurrently(midiPorts);
        }
    }

    private void openPortsConcurrently(List<T> ports) {
        if (ports.isEmpty()) {
            return;
        }
        try (ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor()) {
            var futures = ports.stream()
                    .map(midiPort -> executor.submit(midiPort::open))
                    .toList();
            RuntimeException failure = awaitAll(futures, "open");
            if (failure != null) {
                throw failure;
            }
        }
    }

    private RuntimeException awaitAll(List<? extends Future<?>> futures, String operation) {
        RuntimeException failure = null;
        for (Future<?> future : futures) {
            try {
                future.get();
            } catch (InterruptedException e) {
                Thread.currentThread()
                        .interrupt();
                if (failure == null) {
                    failure = new MidiError("Interrupted while trying to " + operation + " " + groupName + " ports", e);
                }
            } catch (ExecutionException e) {
                Throwable cause = e.getCause();
                if (failure == null) {
                    failure = cause instanceof RuntimeException runtime
                            ? runtime
                            : new MidiError("Unable to " + operation + " " + groupName + " ports", cause);
                }
            }
        }
        return failure;
    }

    private List<String> resolvePortNames(ProjectConfiguration cfg) {
        return deviceOrPortNames.stream()
                .map(deviceOrPortName -> cfg.getMidiDeviceLibrary()
                        .getDevice(deviceOrPortName)
                        .map(this::getPort)
                        .orElse(deviceOrPortName))
                .toList();
    }

    private List<MidiDeviceDefinition> getMidiDeviceDefinitions(ProjectConfiguration cfg) {
        return deviceOrPortNames.stream()
                .map(deviceOrPortName -> cfg.getMidiDeviceLibrary()
                        .getDevice(deviceOrPortName))
                .flatMap(Optional::stream)
                .toList();
    }
}
