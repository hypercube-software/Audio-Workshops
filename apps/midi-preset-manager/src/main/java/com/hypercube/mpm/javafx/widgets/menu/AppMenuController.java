package com.hypercube.mpm.javafx.widgets.menu;

import com.hypercube.mpm.app.DeviceLibraryBackupService;
import com.hypercube.mpm.app.DeviceStateManager;
import com.hypercube.mpm.app.DeviceToolBox;
import com.hypercube.mpm.app.FolderOpener;
import com.hypercube.mpm.api.RemoteControlApiService;
import com.hypercube.mpm.app.MidiPortsRefreshService;
import com.hypercube.mpm.app.NetworkServerService;
import com.hypercube.mpm.app.PatchesManager;
import com.hypercube.mpm.app.ProjectLoadNotifier;
import com.hypercube.mpm.app.RemoteAccessService;
import com.hypercube.mpm.app.RemoteClientSessionService;
import com.hypercube.mpm.app.RemoteSessionException;
import com.hypercube.mpm.app.SonoBusClientService;
import com.hypercube.mpm.app.SonoBusNotFoundException;
import com.hypercube.mpm.app.WindowsMidiCache;
import com.hypercube.mpm.config.ConfigurationService;
import com.hypercube.mpm.config.MpmFolders;
import com.hypercube.mpm.config.MpmSettingsService;
import com.hypercube.mpm.config.ProjectConfiguration;
import com.hypercube.mpm.config.RemoteAccessSettingsService;
import com.hypercube.mpm.config.SonoBusClientMode;
import com.hypercube.mpm.config.SonoBusLaunchSettings;
import com.hypercube.mpm.javafx.bootstrap.JavaFXApplication;
import com.hypercube.mpm.javafx.event.SelectionChangedEvent;
import com.hypercube.mpm.javafx.widgets.WidgetIdentifiers;
import com.hypercube.mpm.javafx.widgets.dialog.about.AboutDialogController;
import com.hypercube.mpm.javafx.widgets.dialog.generic.GenericDialogController;
import com.hypercube.mpm.javafx.widgets.dialog.log.LogDialog;
import com.hypercube.mpm.javafx.widgets.dialog.log.LogDialogController;
import com.hypercube.mpm.javafx.widgets.dialog.modulation.ModulationMatrixDialog;
import com.hypercube.mpm.javafx.widgets.dialog.modulation.ModulationMatrixDialogController;
import com.hypercube.mpm.midi.ModulationMatrixKind;
import com.hypercube.mpm.javafx.widgets.dialog.ports.DevicesPortsDialog;
import com.hypercube.mpm.javafx.widgets.dialog.progress.ProgressDialog;
import com.hypercube.mpm.javafx.widgets.dialog.progress.ProgressDialogController;
import com.hypercube.mpm.javafx.widgets.dialog.client.ClientSettingsDialogController;
import com.hypercube.mpm.javafx.widgets.dialog.project.ProjectDialog;
import com.hypercube.mpm.javafx.widgets.dialog.server.ServerSettingsDialogController;
import com.hypercube.mpm.javafx.widgets.dialog.sonobus.SonoBusMissingDialogController;
import com.hypercube.mpm.javafx.widgets.dialog.sonobus.SonoBusVstDialogController;
import com.hypercube.mpm.javafx.widgets.dialog.sysex.SysexToolboxDialog;
import com.hypercube.mpm.model.MainModel;
import com.hypercube.util.javafx.controller.Controller;
import com.hypercube.util.javafx.controller.DialogController;
import com.hypercube.util.javafx.controller.DialogIcon;
import com.hypercube.util.javafx.controller.JavaFXSpringController;
import com.hypercube.util.javafx.worker.LongWork;
import com.hypercube.workshop.midiworkshop.api.ports.local.out.MidiOutPort;
import com.hypercube.workshop.midiworkshop.api.presets.MidiPresetCategory;
import com.hypercube.workshop.midiworkshop.api.presets.MidiPresetIdentity;
import com.hypercube.workshop.midiworkshop.api.presets.crawler.CrawlingDomain;
import com.hypercube.workshop.midiworkshop.api.thread.CancelNotifier;
import jakarta.annotation.PostConstruct;
import javafx.animation.PauseTransition;
import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.CheckMenuItem;
import javafx.scene.control.MenuBar;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import javafx.util.Duration;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;

import java.io.File;
import java.net.URL;
import java.util.*;
import java.util.concurrent.CancellationException;
import java.util.concurrent.atomic.AtomicReference;

@Slf4j
@JavaFXSpringController
@SuppressWarnings("unused")
public class AppMenuController extends Controller<MenuBar, MainModel> implements Initializable {
    @FXML
    MenuBar root;

    @FXML
    CheckMenuItem menuAlwaysOnTop;
    @FXML
    CheckMenuItem menuTotalRecallOnStart;
    @Autowired
    PatchesManager patchesManager;
    @Autowired
    DeviceToolBox deviceToolBox;
    @Autowired
    ConfigurationService configurationService;
    @Autowired
    MpmSettingsService mpmSettingsService;
    @Autowired
    ProjectLoadNotifier projectLoadNotifier;
    @Autowired
    DeviceStateManager deviceStateManager;
    @Autowired
    MidiPortsRefreshService midiPortsRefreshService;
    @Autowired
    NetworkServerService networkServerService;
    @Autowired
    RemoteAccessService remoteAccessService;
    @Autowired
    SonoBusClientService sonoBusClientService;
    @Autowired
    RemoteClientSessionService remoteClientSessionService;
    @Autowired
    RemoteControlApiService remoteControlApiService;
    @Autowired
    RemoteAccessSettingsService remoteAccessSettingsService;
    @Autowired
    DeviceLibraryBackupService deviceLibraryBackupService;

    private LogDialogController logDialogController;
    private ModulationMatrixDialogController modulationMatrixDialog;
    private ModulationMatrixKind modulationMatrixKind;
    private boolean windowsMidiCacheWarningShown;
    private com.hypercube.mpm.config.ClientSettings activeVstClientSettings;

    @PostConstruct
    public void init() {
        setModel(MainModel.getObservableInstance());
        sonoBusClientService.addExitListener(this::onSonoBusClientExited);
        remoteAccessService.addSonoBusExitListener(this::onSonoBusServerExited);
        remoteClientSessionService.addGracefulCloseListener(this::onRemoteClientSessionClosedByServer);
    }

    private void onRemoteClientSessionClosedByServer(String definition) {
        Platform.runLater(() -> {
            log.info("Remote client session gracefully closed by the server ({})", definition);
            boolean vst = remoteAccessSettingsService.getSettings()
                    .getClient()
                    .getSonoBusMode() == SonoBusClientMode.VST;
            String message = vst
                    ? "The server closed the session, closing the remote session..."
                    : "The server closed the session, stopping SonoBus...";
            runWithBusyDialog("Closing client", message, "CloseClient", () -> {
                try {
                    remoteClientSessionService.disconnect();
                } catch (RuntimeException e) {
                    log.error("Unable to close the remote session after server shutdown", e);
                }
                if (!vst) {
                    try {
                        sonoBusClientService.stop();
                    } catch (RuntimeException e) {
                        log.error("Unable to stop client SonoBus after server shutdown", e);
                    }
                }
            });
            activeVstClientSettings = null;
            getModel().setSonoBusClientRunning(false);
            getModel().setSonoBusVstClientRunning(false);
            GenericDialogController.info("Remote session closed",
                    "Your session has been gracefully closed by the server.");
        });
    }

    private void onSonoBusClientExited(int exitCode) {
        Platform.runLater(() -> {
            log.warn("SonoBus client process exited unexpectedly (exit code {})", exitCode);
            activeVstClientSettings = null;
            getModel().setSonoBusClientRunning(false);
            getModel().setSonoBusVstClientRunning(false);
            runWithBusyDialog("Closing client", "SonoBus stopped, closing the remote session...", "CloseClientAfterExit", () -> {
                try {
                    remoteClientSessionService.disconnect();
                } catch (RuntimeException e) {
                    log.error("Unable to close the remote session after SonoBus exit", e);
                }
            });
            if (exitCode != 0) {
                GenericDialogController.warn("Client stopped",
                        "SonoBus stopped unexpectedly (exit code %d).\nThe client session has been closed.".formatted(exitCode));
            }
        });
    }

    private void onSonoBusServerExited(int exitCode) {
        Platform.runLater(() -> {
            log.warn("SonoBus server process exited unexpectedly (exit code {})", exitCode);
            if (exitCode != 0) {
                GenericDialogController.warn("Server stopped",
                        "SonoBus stopped unexpectedly (exit code %d).\nRemote access has been stopped.".formatted(exitCode));
            }
        });
    }

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        setView(root);
        refreshTotalRecallOnStartMenu();
    }

    private void refreshTotalRecallOnStartMenu() {
        menuTotalRecallOnStart.setSelected(mpmSettingsService.isTotalRecallOnStart());
    }

    @FXML
    public void onMenuTotalRecallOnStart(ActionEvent event) {
        mpmSettingsService.setTotalRecallOnStart(menuTotalRecallOnStart.isSelected());
    }

    @FXML
    public void onMenuScanMidiPorts(ActionEvent event) {
        runLongTask(new LongWork<Void>("rescanMidiPorts", () -> {
            midiPortsRefreshService.refresh();
            runLaterOnJavaFXThread(this::showWindowsMidiCacheWarning);
            return null;
        }));
    }

    private void showWindowsMidiCacheWarning() {
        if (windowsMidiCacheWarningShown || !WindowsMidiCache.requiresRestartForHotplug()) {
            return;
        }
        windowsMidiCacheWarningShown = true;
        GenericDialogController.warn("MIDI device rescan", """
                Windows 10 cannot detect MIDI devices plugged in after the application starts,
                and there is no solution for this limitation. You must restart MIDI Preset Manager
                to use a device connected after launch. However, this has been fixed in Windows 11.
                """);
    }

    @FXML
    public void onMenuExtractPatchNames(ActionEvent event) {
        if (getModel().getCurrentDeviceState() == null) {
            return;
        }
        var deviceName = getModel().getCurrentDeviceState()
                .getId()
                .getName();
        String modeName = getModel().getCurrentDeviceState()
                .getId()
                .getMode();
        CrawlingDomain crawlingDomain = new CrawlingDomain(deviceName, Set.of(modeName),
                new HashSet<>(getModel().getCurrentDeviceState()
                        .getSelectedBankNames())
        );
        extractPatchNames(crawlingDomain, "Extract patch names from device '%s'...".formatted(deviceName));
    }

    @FXML
    public void onMenuExtractAllPatchNames(ActionEvent event) {
        if (getModel().getCurrentDeviceState() == null) {
            return;
        }
        var deviceName = getModel().getCurrentDeviceState()
                .getId()
                .getName();
        CrawlingDomain crawlingDomain = CrawlingDomain.everything(deviceName);
        extractPatchNames(crawlingDomain, "Extract patch names from device '%s'...".formatted(deviceName));
    }

    private void extractPatchNames(CrawlingDomain crawlingDomain, String header) {
        CancelNotifier cancelNotifier = new CancelNotifier();
        ProgressDialogController dlg = DialogController.buildDialog(ProgressDialog.class, JavaFXApplication.getMainStage(), DialogIcon.NONE, true);
        dlg.enablePatchDetails();
        dlg.updateTextHeader(header);
        dlg.updateProgress(0, "");
        dlg.setCancelNotifier(cancelNotifier);
        LongWork<Void> longWork = new LongWork<Void>("ExtractPatchNames", () -> {
            deviceToolBox.dumpPresets(crawlingDomain, (device, midiPreset, currentCount, totalCount) -> {
                double progress = (double) currentCount / totalCount;
                MidiPresetIdentity midiPresetId = midiPreset.getId();
                dlg.updatePatchDetails(currentCount, totalCount,
                        midiPresetId.deviceMode(),
                        midiPresetId.name(),
                        midiPresetId.bankName(),
                        midiPresetId.category(),
                        midiPreset.getCommand());
                dlg.updateProgress(progress);
            }, cancelNotifier);
            return null;
        });
        runLongTaskWithDialog(dlg, longWork);
    }

    @FXML
    public void onMenuOpenDeviceToolBox(ActionEvent event) {
        var dlg = DialogController.buildDialog(SysexToolboxDialog.class, JavaFXApplication.getMainStage(), DialogIcon.NONE, false);
        dlg.showAndWait();
    }

    @FXML
    public void onMenuApplicationLog(ActionEvent event) {
        if (logDialogController != null
                && logDialogController.getDialogStage() != null
                && logDialogController.getDialogStage()
                .isShowing()) {
            logDialogController.getDialogStage()
                    .toFront();
            return;
        }
        logDialogController = DialogController.buildWindow(LogDialog.class, JavaFXApplication.getMainStage());
        logDialogController.setTitle("Application log");
        logDialogController.show();
    }

    @FXML
    public void onMenuAbout(ActionEvent event) {
        AboutDialogController.show(JavaFXApplication.getMainStage());
    }

    @FXML
    public void onMenuAllNotesOff(ActionEvent event) {
        ProjectConfiguration projectConfiguration = configurationService.getProjectConfiguration();
        projectConfiguration
                .getMidiDeviceLibrary()
                .getDevices()
                .forEach((name, device) -> projectConfiguration
                        .getMidiPortsManager()
                        .getOutput(device.getOutputMidiDevice())
                        .filter(MidiOutPort::isOpen)
                        .ifPresent(port -> {
                            log.info("Send all off to MIDI port '{}'...", port.getName());
                            port.sendAllOff();
                        }));
    }

    @FXML
    public void onMenuUpdateCategories(ActionEvent event) {
        runLongTask(new LongWork<Void>("updateCategories", () -> {
            getModel().getCurrentDeviceState()
                    .getCurrentSearchOutput()
                    .stream()
                    .filter(patch -> patch.getCategory() == null || patch.getCategory()
                            .equals(MidiPresetCategory.UNKNOWN))
                    .forEach(patch -> getModel().getModeCategories()
                            .stream()
                            .filter(c -> c.matches(patch.getName()))
                            .findFirst()
                            .ifPresent(category -> {
                                log.info("'{}' is category '{}'", patch.getName(), category);
                                patchesManager.changePatchCategory(patch, category.name());
                            }));
            refreshPatches();
            return null;
        }));
    }

    @FXML
    public void onMenuOpenProject(ActionEvent event) {
        FileChooser fileChooser = new FileChooser();
        fileChooser.setInitialFileName(configurationService.getConfigFile()
                .getName());
        fileChooser.setInitialDirectory(configurationService.getConfigFile()
                .getParentFile());
        fileChooser.setTitle("Open project...");
        addProjectFilters(fileChooser);
        File selectedFile = fileChooser.showOpenDialog(JavaFXApplication.getMainStage());
        if (selectedFile != null) {
            configurationService.setConfigFile(selectedFile);
            configurationService.loadConfig();
            deviceStateManager.restoreProjectFromConfig();
            projectLoadNotifier.projectLoaded();
        }
    }

    @FXML
    public void onMenuSaveProject(ActionEvent event) {
        FileChooser fileChooser = new FileChooser();
        fileChooser.setInitialFileName(configurationService.getConfigFile()
                .getName());
        fileChooser.setInitialDirectory(configurationService.getConfigFile()
                .getParentFile());
        fileChooser.setTitle("Save project as...");
        addProjectFilters(fileChooser);
        File selectedFile = fileChooser.showSaveDialog(JavaFXApplication.getMainStage());
        if (selectedFile != null) {
            configurationService.setConfigFile(selectedFile);
            configurationService.saveConfig();
        }
    }

    @FXML
    public void onMenuEditProject(ActionEvent event) {
        var dlg = DialogController.buildDialog(ProjectDialog.class, JavaFXApplication.getMainStage(), DialogIcon.NONE, false);
        dlg.showAndWait();

    }

    /**
     * Open the folder holding the favorites, the project and the log of the application.
     */
    @FXML
    public void onMenuOpenSettingsFolder(ActionEvent event) {
        openFolder(MpmFolders.getDataFolder(), "settings");
    }

    /**
     * Open the device library in use: the {@code MDL_FOLDER} folder when it is defined, the copy stored in the
     * settings folder otherwise.
     */
    @FXML
    public void onMenuOpenDeviceLibraryFolder(ActionEvent event) {
        openFolder(MpmFolders.getDeviceLibraryFolder(), "device library");
    }

    private void openFolder(File folder, String description) {
        log.info("Open {} folder: {}", description, folder.getAbsolutePath());
        if (!FolderOpener.open(folder)) {
            GenericDialogController.error("Unable to open the folder", """
                    The %s folder could not be opened:
                    %s""".formatted(description, folder.getAbsolutePath()));
        }
    }

    /**
     * A project is a YAML file stored with the {@code .mpm} extension registered by the installers, so a
     * double click on a project opens MPM with that project.
     */
    private void addProjectFilters(FileChooser fileChooser) {
        fileChooser.getExtensionFilters()
                .addAll(
                        new FileChooser.ExtensionFilter("MPM project", "*.mpm"),
                        new FileChooser.ExtensionFilter("All files", "*.*")
                );
    }

    @FXML
    public void onMenuStartServer(ActionEvent event) {
        if (getModel().isSonoBusClientRunning()) {
            GenericDialogController.warn("Server unavailable",
                    "A client session is already running.\nStop the client before starting the server.");
            return;
        }
        try {
            var status = remoteAccessService.start();
            remoteControlApiService.restartIfChanged();
            String sonoBusError = status.getSonoBus()
                    .getLastError();
            var settings = remoteAccessSettingsService.getSettings()
                    .getServer();
            if (sonoBusError != null) {
                GenericDialogController.warn("SonoBus", describeSonoBusError(settings, "Networking > Server settings...", sonoBusError));
            } else if (status.getSonoBus()
                    .getRunning()) {
                // Connection and group join are asynchronous in SonoBus: check the log a
                // little later to report errors such as an already used session name.
                scheduleSonoBusErrorCheck(() -> {
                    var current = remoteAccessService.getStatus();
                    return current.getSonoBus()
                            .getRunning() ? current.getSonoBus()
                                    .getLastError() : null;
                }, "Networking > Server settings...");
            }
        } catch (SonoBusNotFoundException e) {
            log.warn("SonoBus executable not found", e);
            locateSonoBus().ifPresent(file -> {
                remoteAccessSettingsService.mutate(root -> root.getServer()
                        .setSonoBusExecutable(file.getAbsolutePath()));
                onMenuStartServer(event);
            });
        } catch (RuntimeException e) {
            log.error("Unable to start remote access", e);
            GenericDialogController.error("Unable to start remote access",
                    "The server could not be started:\n%s".formatted(rootCauseMessage(e)));
        }
    }

    @FXML
    public void onMenuStartSonoBus(ActionEvent event) {
        if (getModel().isServerListening() || networkServerService.isListening()) {
            GenericDialogController.warn("Client unavailable",
                    "The MIDI network server is already running.\nStop the server before starting the client.");
            return;
        }
        try {
            var settings = remoteAccessSettingsService.getSettings()
                    .getClient()
                    .copy();
            remoteClientSessionService.connect(settings);
            if (settings.isSonoBusDisabled()) {
                getModel().setSonoBusClientRunning(true);
                getModel().setSonoBusVstClientRunning(false);
                activeVstClientSettings = null;
                log.info("Remote client session started without SonoBus (disabled by the server)");
                return;
            }
            if (settings.getSonoBusMode() == SonoBusClientMode.VST) {
                getModel().setSonoBusClientRunning(true);
                getModel().setSonoBusVstClientRunning(true);
                activeVstClientSettings = settings;
                log.info("Remote client session started in VST mode: session '{}', server {}",
                        settings.getSessionName(), settings.resolveSonoBusServer());
                SonoBusVstDialogController.show(JavaFXApplication.getMainStage(), settings);
                return;
            }
            try {
                sonoBusClientService.start(settings);
            } catch (RuntimeException e) {
                remoteClientSessionService.disconnect();
                throw e;
            }
            getModel().setSonoBusClientRunning(true);
            getModel().setSonoBusVstClientRunning(false);
            activeVstClientSettings = null;
            String sonoBusError = sonoBusClientService.getLastError();
            if (sonoBusError != null) {
                GenericDialogController.warn("SonoBus", describeSonoBusError(settings, "Networking > Client settings...", sonoBusError));
            } else {
                scheduleSonoBusErrorCheck(() -> sonoBusClientService.isRunning()
                        ? sonoBusClientService.getLastError()
                        : null, "Networking > Client settings...");
            }
        } catch (SonoBusNotFoundException e) {
            log.warn("SonoBus executable not found", e);
            locateSonoBus().ifPresent(file -> {
                remoteAccessSettingsService.mutate(root -> root.getClient()
                        .setSonoBusExecutable(file.getAbsolutePath()));
                onMenuStartSonoBus(event);
            });
        } catch (RuntimeException e) {
            log.error("Unable to start client", e);
            String message = e instanceof RemoteSessionException ? e.getMessage() : rootCauseMessage(e);
            GenericDialogController.error("Unable to start client",
                    "The client could not be started:\n%s".formatted(message));
        }
    }

    private Optional<File> locateSonoBus() {
        return SonoBusMissingDialogController.ask(JavaFXApplication.getMainStage());
    }

    @FXML
    public void onMenuShowVstConnection(ActionEvent event) {
        if (!getModel().isSonoBusVstClientRunning()) {
            return;
        }
        com.hypercube.mpm.config.ClientSettings settings = activeVstClientSettings;
        if (settings == null) {
            settings = remoteAccessSettingsService.getSettings()
                    .getClient()
                    .copy();
        }
        SonoBusVstDialogController.show(JavaFXApplication.getMainStage(), settings);
    }

    @FXML
    public void onMenuStopSonoBus(ActionEvent event) {
        boolean vst = remoteAccessSettingsService.getSettings()
                .getClient()
                .getSonoBusMode() == SonoBusClientMode.VST;
        AtomicReference<RuntimeException> stopFailure = new AtomicReference<>();
        AtomicReference<RuntimeException> disconnectFailure = new AtomicReference<>();
        String header = vst ? "Closing client" : "Stopping client";
        String message = vst
                ? "Closing the remote MIDI session..."
                : "Stopping SonoBus and closing the remote session...";
        runWithBusyDialog(header, message, "StopClient", () -> {
            if (!vst) {
                // Stop SonoBus first so it does not try to reconnect to a tunnel that is being closed.
                try {
                    sonoBusClientService.stop();
                } catch (RuntimeException e) {
                    stopFailure.set(e);
                }
            }
            try {
                remoteClientSessionService.disconnect();
            } catch (RuntimeException e) {
                disconnectFailure.set(e);
            }
        });
        activeVstClientSettings = null;
        getModel().setSonoBusClientRunning(false);
        getModel().setSonoBusVstClientRunning(false);
        if (stopFailure.get() != null) {
            log.error("Unable to stop client", stopFailure.get());
            GenericDialogController.error("Unable to stop client", rootCauseMessage(stopFailure.get()));
        }
        if (disconnectFailure.get() != null) {
            log.error("Unable to close the remote session", disconnectFailure.get());
        }
    }

    /**
     * Run a potentially blocking stop operation off the JavaFX thread while showing a modal busy
     * dialog, so the window stays responsive and does not look frozen.
     */
    private void runWithBusyDialog(String header, String message, String threadName, Runnable work) {
        ProgressDialogController dlg = DialogController.buildDialog(ProgressDialog.class,
                JavaFXApplication.getMainStage(), DialogIcon.NONE, true);
        dlg.configureBusy(header, message);
        runLongTaskWithDialog(dlg, new LongWork<Void>(threadName, () -> {
            work.run();
            return null;
        }));
    }

    private void scheduleSonoBusErrorCheck(java.util.function.Supplier<String> errorSupplier, String settingsMenu) {
        PauseTransition delay = new PauseTransition(Duration.seconds(4));
        delay.setOnFinished(finished -> {
            String sonoBusError = errorSupplier.get();
            if (sonoBusError != null) {
                log.warn("SonoBus reported an error: {}", sonoBusError);
                var settings = settingsMenu.contains("Client")
                        ? remoteAccessSettingsService.getSettings()
                                .getClient()
                        : remoteAccessSettingsService.getSettings()
                                .getServer();
                GenericDialogController.warn("SonoBus", describeSonoBusError(settings, settingsMenu, sonoBusError));
            }
        });
        delay.play();
    }

    private String describeSonoBusError(SonoBusLaunchSettings settings, String settingsMenu, String error) {
        if (error.contains("couldn't join group") && error.contains("wrong password")) {
            return """
                    SonoBus could not join the session '%s' on %s: this session name already exists with another password.
                    Choose a different session name in %s, or use the matching password.

                    SonoBus said: %s""".formatted(settings.getSessionName(), settings.getSonoBusServer(), settingsMenu, error);
        }
        if (error.contains("couldn't bind UDP socket")) {
            return """
                    SonoBus could not bind UDP port %d (another application may already be using it).
                    Stop the other application or choose another MPM server port in %s.

                    SonoBus said: %s""".formatted(settings.getSonoBusUdpPort(), settingsMenu, error);
        }
        return "SonoBus reported an error:\n%s".formatted(error);
    }

    @FXML
    public void onMenuServerSettings(ActionEvent event) {
        var settings = ServerSettingsDialogController.ask(JavaFXApplication.getMainStage(),
                remoteAccessSettingsService.getSettings()
                        .getServer(),
                "Save",
                remoteAccessSettingsService.getSettings()
                        .getHostHistory());
        if (settings.isEmpty()) {
            return;
        }
        try {
            remoteAccessService.updateSettings(settings.get());
            remoteControlApiService.restartIfChanged();
        } catch (RuntimeException e) {
            log.error("Unable to save remote settings", e);
            GenericDialogController.error("Unable to save server settings", rootCauseMessage(e));
        }
    }

    @FXML
    public void onMenuClientSettings(ActionEvent event) {
        var settings = ClientSettingsDialogController.ask(JavaFXApplication.getMainStage(),
                remoteAccessSettingsService.getSettings()
                        .getClient(),
                remoteAccessSettingsService.getSettings()
                        .getHostHistory());
        if (settings.isEmpty()) {
            return;
        }
        try {
            remoteAccessSettingsService.mutate(root -> root.setClient(settings.get()
                    .copy()));
        } catch (RuntimeException e) {
            log.error("Unable to save client settings", e);
            GenericDialogController.error("Unable to save client settings", rootCauseMessage(e));
        }
    }

    @FXML
    public void onMenuStopServer(ActionEvent event) {
        AtomicReference<RuntimeException> failure = new AtomicReference<>();
        runWithBusyDialog("Stopping server", "Stopping the remote access session and SonoBus...", "StopServer", () -> {
            try {
                remoteAccessService.stop();
            } catch (RuntimeException e) {
                failure.set(e);
            }
        });
        if (failure.get() != null) {
            log.error("Unable to stop remote access", failure.get());
            GenericDialogController.error("Unable to stop remote access", rootCauseMessage(failure.get()));
        }
    }

    private String rootCauseMessage(Throwable error) {
        Throwable cause = error;
        while (cause.getCause() != null) {
            cause = cause.getCause();
        }
        return Optional.ofNullable(cause.getMessage())
                .orElseGet(cause::toString);
    }

    @FXML
    public void onMenuExit(ActionEvent event) {
        Platform.exit();
    }

    @FXML
    public void onMenuReloadMidiDeviceLibrary(ActionEvent event) {
        deviceStateManager.reloadMidiDeviceLibrary();
        Optional.ofNullable(getModel().getCurrentDeviceState())
                .flatMap(state -> configurationService.getProjectConfiguration()
                        .getMidiDeviceLibrary()
                        .getDevice(state
                                .getId()
                                .getName()))
                .ifPresent(device -> {
                    getModel().setCurrentDeviceState(null);
                    forceDeviceChange(device.getDeviceName());
                });
        refreshPatches();
    }

    @FXML
    public void onMenuBackupDeviceLibrary(ActionEvent event) {
        File libraryFolder = MpmFolders.getDeviceLibraryFolder();
        CancelNotifier cancelNotifier = new CancelNotifier();
        ProgressDialogController dlg = DialogController.buildDialog(ProgressDialog.class, JavaFXApplication.getMainStage(), DialogIcon.NONE, true);
        dlg.updateTextHeader("Backup device library...");
        dlg.updateProgress(0, "Scanning device library...");
        dlg.setCancelNotifier(cancelNotifier);
        AtomicReference<File> backupFile = new AtomicReference<>();
        AtomicReference<Throwable> failure = new AtomicReference<>();
        LongWork<Void> longWork = new LongWork<>("BackupDeviceLibrary", () -> {
            try {
                backupFile.set(deviceLibraryBackupService.backup(libraryFolder, (current, total, entryName) -> {
                    double progress = total == 0 ? 1.0 : (double) current / total;
                    dlg.updateProgress(progress, total == 0 ? "No user files to backup" : "File %d/%d".formatted(current, total));
                }, cancelNotifier));
            } catch (CancellationException e) {
                log.info("Device library backup cancelled");
            } catch (Throwable e) {
                failure.set(e);
                log.error("Unable to backup device library", e);
            }
            return null;
        });
        runLongTaskWithDialog(dlg, longWork);
        if (backupFile.get() != null) {
            GenericDialogController.info("Device library backup",
                    "Backup created:\n%s".formatted(backupFile.get()
                            .getAbsolutePath()));
        } else if (failure.get() != null) {
            GenericDialogController.error("Unable to backup device library", rootCauseMessage(failure.get()));
        }
    }

    @FXML
    public void onMenuTotalRecallNow(ActionEvent event) {
        deviceStateManager.initDevices();
    }

    @FXML
    public void onMenuAlwaysOnTop(ActionEvent event) {
        Stage stage = (Stage) getView().getScene()
                .getWindow();
        stage.setAlwaysOnTop(!stage.isAlwaysOnTop());
        menuAlwaysOnTop.setSelected(stage.isAlwaysOnTop());
    }

    @FXML
    public void onMenuDevicesPorts(ActionEvent event) {
        var dlg = DialogController.buildDialog(DevicesPortsDialog.class, JavaFXApplication.getMainStage(), DialogIcon.NONE, false);
        dlg.showAndWait();
    }

    @FXML
    public void onMenuModulationMatrix(ActionEvent event) {
        showModulationMatrix(ModulationMatrixKind.INPUTS);
    }

    @FXML
    public void onMenuDawModulationMatrix(ActionEvent event) {
        showModulationMatrix(ModulationMatrixKind.DAW);
    }

    private void showModulationMatrix(ModulationMatrixKind kind) {
        ModulationMatrixKind requested = kind == null ? ModulationMatrixKind.INPUTS : kind;
        if (modulationMatrixDialog != null
                && modulationMatrixDialog.getDialogStage() != null
                && modulationMatrixDialog.getDialogStage()
                        .isShowing()) {
            if (modulationMatrixKind != requested) {
                modulationMatrixKind = requested;
                modulationMatrixDialog.configure(requested);
            }
            Stage stage = modulationMatrixDialog.getDialogStage();
            if (stage.isIconified()) {
                stage.setIconified(false);
            }
            stage.toFront();
            stage.requestFocus();
            return;
        }
        modulationMatrixKind = requested;
        modulationMatrixDialog = DialogController.buildDialog(ModulationMatrixDialog.class,
                JavaFXApplication.getMainStage(), DialogIcon.NONE, false);
        if (requested == ModulationMatrixKind.DAW) {
            modulationMatrixDialog.configure(requested);
        }
        modulationMatrixDialog.show();
    }


    private void refreshPatches() {
        runOnJavaFXThread(() -> {
            patchesManager.refreshPatches();
            deviceStateManager.saveDeviceState();
        });
    }

    private void forceDeviceChange(String deviceName) {
        var selectedIndexes = List.of(getModel().getDevices()
                .indexOf(deviceName));
        List<String> selectedDevice = List.of(deviceName);
        log.info("AppMenuController::forceDeviceChange: {} at index {}", deviceName, selectedIndexes.getFirst());
        fireEvent(SelectionChangedEvent.class, WidgetIdentifiers.WIDGET_ID_DEVICE, selectedIndexes, selectedDevice);
    }
}
