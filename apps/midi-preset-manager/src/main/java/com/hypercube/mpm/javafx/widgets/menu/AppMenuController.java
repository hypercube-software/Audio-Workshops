package com.hypercube.mpm.javafx.widgets.menu;

import com.hypercube.mpm.app.DeviceLibraryBackupService;
import com.hypercube.mpm.app.DeviceStateManager;
import com.hypercube.mpm.app.DeviceToolBox;
import com.hypercube.mpm.app.FolderOpener;
import com.hypercube.mpm.app.MidiPortsRefreshService;
import com.hypercube.mpm.app.NetworkServerService;
import com.hypercube.mpm.app.PatchesManager;
import com.hypercube.mpm.app.WindowsMidiCache;
import com.hypercube.mpm.config.ConfigurationService;
import com.hypercube.mpm.config.MpmFolders;
import com.hypercube.mpm.config.ProjectConfiguration;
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
import com.hypercube.mpm.javafx.widgets.dialog.project.ProjectDialog;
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
import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.CheckMenuItem;
import javafx.scene.control.MenuBar;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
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
    DeviceStateManager deviceStateManager;
    @Autowired
    MidiPortsRefreshService midiPortsRefreshService;
    @Autowired
    NetworkServerService networkServerService;
    @Autowired
    DeviceLibraryBackupService deviceLibraryBackupService;

    private LogDialogController logDialogController;
    private ModulationMatrixDialogController modulationMatrixDialog;
    private ModulationMatrixKind modulationMatrixKind;
    private boolean windowsMidiCacheWarningShown;

    @PostConstruct
    public void init() {
        setModel(MainModel.getObservableInstance());
    }

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        setView(root);
        refreshTotalRecallOnStartMenu();
    }

    private void refreshTotalRecallOnStartMenu() {
        menuTotalRecallOnStart.setSelected(configurationService.getProjectConfiguration()
                .isTotalRecallOnStart());
    }

    @FXML
    public void onMenuTotalRecallOnStart(ActionEvent event) {
        configurationService.getProjectConfiguration()
                .setTotalRecallOnStart(menuTotalRecallOnStart.isSelected());
        configurationService.saveConfig();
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
            refreshTotalRecallOnStartMenu();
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
        try {
            networkServerService.start();
        } catch (RuntimeException e) {
            log.error("Unable to start the MIDI network server", e);
            GenericDialogController.error("Unable to start the MIDI network server",
                    "The server could not listen on port %d:\n%s".formatted(
                            networkServerService.getPort(),
                            rootCauseMessage(e)));
        }
    }

    @FXML
    public void onMenuStopServer(ActionEvent event) {
        try {
            networkServerService.stop();
        } catch (RuntimeException e) {
            log.error("Unable to stop the MIDI network server", e);
            GenericDialogController.error("Unable to stop the MIDI network server", rootCauseMessage(e));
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
