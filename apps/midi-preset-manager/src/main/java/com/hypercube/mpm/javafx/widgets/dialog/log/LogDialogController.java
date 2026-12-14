package com.hypercube.mpm.javafx.widgets.dialog.log;

import com.hypercube.mpm.app.FolderOpener;
import com.hypercube.mpm.config.MpmFolders;
import com.hypercube.mpm.javafx.widgets.dialog.generic.GenericDialogController;
import com.hypercube.util.javafx.controller.ControllerHelper;
import com.hypercube.util.javafx.controller.DialogController;
import com.hypercube.util.javafx.controller.JavaFXSpringController;
import com.hypercube.util.javafx.view.properties.PropertiesHelper;
import com.hypercube.util.javafx.view.properties.SceneListener;
import javafx.animation.Animation;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.beans.binding.Bindings;
import javafx.collections.FXCollections;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.SelectionMode;
import javafx.scene.control.Tooltip;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.scene.text.Font;
import javafx.util.Duration;
import lombok.extern.slf4j.Slf4j;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.AbstractList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.stream.Collectors;

/**
 * Non-modal window showing the log file currently written by the application.
 * <p>The scrollbar spans the whole file through a lazy random-access list backed by a sparse
 * byte-offset index. Lines are read by small blocks from disk when they become visible and cached
 * with a bounded LRU cache, so even a huge file is never loaded into the JavaFX widget.</p>
 */
@Slf4j
@JavaFXSpringController
public class LogDialogController extends DialogController<LogDialog, Void> implements SceneListener {
    /**
     * When the log grew faster than this between two polls, rebuild the index instead of reading
     * a huge delta on the JavaFX thread.
     */
    private static final long MAX_DELTA_BYTES = 256 * 1024;
    private static final Duration POLL_INTERVAL = Duration.millis(500);
    private static final String TERMINAL_FONT_REGULAR = "/fonts/Unispace-Rg.otf";
    private static final String TERMINAL_FONT_BOLD = "/fonts/Unispace-Bd.otf";

    @FXML
    ListView<LogLine> logList;
    @FXML
    CheckBox followCheckBox;
    @FXML
    Label statusLabel;
    @FXML
    Label lineCountLabel;

    private Path logFile;
    private Timeline pollTimeline;
    private ExecutorService ioExecutor;
    private LogFileIndex logIndex;
    private boolean indexing;
    private boolean active;
    private int buildGeneration;
    private String statusText;

    @Override
    public void onViewLoaded() {
        super.onViewLoaded();
        loadTerminalFonts();
        logList.setItems(FXCollections.observableArrayList());
        logList.setCellFactory(LogLineCell::new);
        logList.setFixedCellSize(18.0);
        logList.getSelectionModel()
                .setSelectionMode(SelectionMode.MULTIPLE);
        PropertiesHelper.onChange(followCheckBox, (oldValue, newValue) -> onFollowChanged());
        if (ControllerHelper.isNonSceneBuilderLaunch()) {
            active = true;
            logFile = MpmFolders.getLogFile()
                    .toPath()
                    .toAbsolutePath()
                    .normalize();
            statusLabel.setTooltip(new Tooltip(logFile.toString()));
            ioExecutor = Executors.newSingleThreadExecutor(Thread.ofVirtual()
                    .name("mpm-log-index-", 0)
                    .factory());
            if (Files.exists(logFile)) {
                scheduleIndexBuild();
            } else {
                updateStatus();
            }
            pollTimeline = new Timeline(new KeyFrame(POLL_INTERVAL, event -> pollLog()));
            pollTimeline.setCycleCount(Animation.INDEFINITE);
        }
    }

    @Override
    public void onSceneAttach(Scene newScene) {
        if (pollTimeline != null && pollTimeline.getStatus() != Animation.Status.RUNNING) {
            pollTimeline.play();
        }
        // Scroll once the window is laid out so the most recent lines are visible.
        runLaterOnJavaFXThread(this::scrollToEnd);
    }

    @Override
    public void onSceneDetach(Scene oldScene) {
        active = false;
        buildGeneration++;
        if (pollTimeline != null) {
            pollTimeline.stop();
        }
        if (ioExecutor != null) {
            ioExecutor.shutdownNow();
        }
    }

    @FXML
    public void onRefresh(ActionEvent event) {
        if (logFile == null) {
            return;
        }
        if (Files.exists(logFile)) {
            scheduleIndexBuild();
        } else {
            clearIndex();
            updateStatus();
        }
    }

    @FXML
    public void onCopy(ActionEvent event) {
        var selectedIndices = logList.getSelectionModel()
                .getSelectedIndices();
        if (selectedIndices.isEmpty()) {
            return;
        }
        var lines = logList.getItems();
        String text = selectedIndices.stream()
                .sorted()
                .map(index -> lines.get(index)
                        .text())
                .collect(Collectors.joining(System.lineSeparator()));
        ClipboardContent content = new ClipboardContent();
        content.putString(text);
        Clipboard.getSystemClipboard()
                .setContent(content);
    }

    @FXML
    public void onClear(ActionEvent event) {
        logList.getSelectionModel()
                .clearSelection();
        if (logFile == null) {
            return;
        }
        if (!Files.exists(logFile)) {
            clearIndex();
            updateStatus();
            return;
        }
        long clearOffset;
        try {
            clearOffset = LogFileReader.readTail(logFile, 1)
                    .endOffset();
        } catch (IOException e) {
            showReadError(e);
            return;
        }
        // Cancel a pending index build and start from the current end of the file: the display
        // becomes empty, and only lines logged from now on will appear.
        buildGeneration++;
        indexing = false;
        logIndex = LogFileIndex.emptyAt(logFile, LogFileIndex.DEFAULT_BLOCK_LINES, clearOffset);
        setLazyItems(logIndex);
        updateStatus();
    }

    @FXML
    public void onOpenFolder(ActionEvent event) {
        if (logFile == null) {
            return;
        }
        File folder = logFile.getParent()
                .toFile();
        log.info("Open log folder: {}", folder.getAbsolutePath());
        if (!FolderOpener.open(folder)) {
            GenericDialogController.error("Unable to open the folder", """
                    The log folder could not be opened:
                    %s""".formatted(folder.getAbsolutePath()));
        }
    }

    @FXML
    public void onClose(ActionEvent event) {
        close();
    }

    private void onFollowChanged() {
        if (logFile == null) {
            return;
        }
        if (followCheckBox.isSelected()) {
            if (logIndex != null) {
                pollLog();
                scrollToEnd();
            } else if (Files.exists(logFile)) {
                scheduleIndexBuild();
            }
        }
        updateStatus();
    }

    private void pollLog() {
        if (logFile == null || !followCheckBox.isSelected() || indexing) {
            return;
        }
        try {
            if (!Files.exists(logFile)) {
                if (logIndex != null) {
                    clearIndex();
                }
                updateStatus();
                return;
            }
            if (logIndex == null) {
                scheduleIndexBuild();
                return;
            }
            long size = Files.size(logFile);
            if (size < logIndex.endOffset()) {
                // The file was truncated (new application run): rebuild the index.
                scheduleIndexBuild();
                return;
            }
            if (size == logIndex.endOffset()) {
                return;
            }
            if (size - logIndex.endOffset() > MAX_DELTA_BYTES) {
                scheduleIndexBuild();
                return;
            }
            int added = logIndex.appendNewLines();
            if (added > 0) {
                setLazyItems(logIndex);
                scrollToEnd();
                updateStatus();
            }
        } catch (IOException e) {
            showReadError(e);
        }
    }

    private void scheduleIndexBuild() {
        if (!active || logFile == null || indexing) {
            return;
        }
        indexing = true;
        int generation = ++buildGeneration;
        logIndex = null;
        logList.setItems(FXCollections.observableArrayList());
        updateStatus();
        Path file = logFile;
        ioExecutor.submit(() -> {
            try {
                LogFileIndex built = LogFileIndex.build(file, LogFileIndex.DEFAULT_BLOCK_LINES);
                runLaterOnJavaFXThread(() -> applyBuiltIndex(generation, built));
            } catch (IOException e) {
                runLaterOnJavaFXThread(() -> {
                    if (!active || generation != buildGeneration) {
                        return;
                    }
                    indexing = false;
                    showReadError(e);
                });
            }
        });
    }

    private void applyBuiltIndex(int generation, LogFileIndex built) {
        if (!active || generation != buildGeneration) {
            return;
        }
        indexing = false;
        logIndex = built;
        setLazyItems(built);
        scrollToEnd();
        updateStatus();
    }

    private void clearIndex() {
        logIndex = null;
        logList.setItems(FXCollections.observableArrayList());
    }

    private void setLazyItems(LogFileIndex index) {
        logList.setItems(FXCollections.observableList(new LazyLogLines(index)));
    }

    private void scrollToEnd() {
        int size = logList.getItems()
                .size();
        if (size > 0) {
            logList.scrollTo(size - 1);
        }
    }

    private void updateStatus() {
        if (logFile == null) {
            return;
        }
        String text;
        if (indexing) {
            text = "INDEXING  " + logFile;
        } else if (!Files.exists(logFile)) {
            text = "WAITING  " + logFile + " (not created yet)";
        } else if (logIndex != null && logIndex.lineCount() == 0) {
            text = "EMPTY  " + logFile;
        } else {
            String state = followCheckBox.isSelected() ? "FOLLOWING" : "PAUSED   ";
            text = "%s  %s".formatted(state, logFile);
        }
        if (!text.equals(statusText)) {
            statusText = text;
            statusLabel.setText(text);
        }
        int lineCount = logIndex == null ? 0 : logIndex.lineCount();
        String lineCountText = "[%d lines]".formatted(lineCount);
        if (!lineCountText.equals(lineCountLabel.getText())) {
            lineCountLabel.setText(lineCountText);
        }
    }

    private void showReadError(IOException error) {
        String message = error.getMessage() == null ? error.getClass()
                .getSimpleName() : error.getMessage();
        String text = "READ ERROR  " + message;
        if (!text.equals(statusText)) {
            statusText = text;
            statusLabel.setText(text);
        }
    }

    private void loadTerminalFonts() {
        loadFont(TERMINAL_FONT_REGULAR);
        loadFont(TERMINAL_FONT_BOLD);
    }

    private void loadFont(String resource) {
        try (InputStream stream = LogDialogController.class.getResourceAsStream(resource)) {
            if (stream != null) {
                Font.loadFont(stream, 12);
            } else {
                log.warn("Log viewer font not found: {}", resource);
            }
        } catch (IOException e) {
            log.warn("Unable to load log viewer font {}", resource, e);
        }
    }

    private static final class LazyLogLines extends AbstractList<LogLine> {
        private final LogFileIndex index;

        LazyLogLines(LogFileIndex index) {
            this.index = index;
        }

        @Override
        public LogLine get(int position) {
            try {
                return index.getLine(position);
            } catch (IOException e) {
                return new LogLine("Unable to read log: " + e.getMessage(), LogLevel.ERROR, 0);
            }
        }

        @Override
        public int size() {
            return index.lineCount();
        }
    }

    private static final class LogLineCell extends ListCell<LogLine> {
        LogLineCell(ListView<LogLine> owner) {
            // Keep the cell at least slightly wider than the viewport so the horizontal scrollbar
            // is always present, while long lines can still extend the scrollable width.
            prefWidthProperty().bind(Bindings.createDoubleBinding(
                    () -> Math.max(naturalPrefWidth(), owner.getWidth() + 4.0),
                    textProperty(), fontProperty(), owner.widthProperty()));
            setOnContextMenuRequested(event -> {
                // Right-click on a row outside the current selection selects that row first.
                if (!isEmpty() && !getListView().getSelectionModel()
                        .isSelected(getIndex())) {
                    getListView().getSelectionModel()
                            .clearAndSelect(getIndex());
                }
            });
        }

        private double naturalPrefWidth() {
            return super.computePrefWidth(-1);
        }

        @Override
        protected void updateItem(LogLine item, boolean empty) {
            super.updateItem(item, empty);
            getStyleClass().removeAll("logWarn", "logError");
            if (empty || item == null) {
                setText(null);
                return;
            }
            setText(item.text());
            switch (item.level()) {
                case WARN -> getStyleClass().add("logWarn");
                case ERROR -> getStyleClass().add("logError");
                case NORMAL -> {
                }
            }
        }
    }
}
