package com.hypercube.mpm.javafx.widgets.dialog.about;

import com.hypercube.mpm.javafx.bootstrap.JavaFXApplication;
import com.hypercube.util.javafx.controller.DialogController;
import com.hypercube.util.javafx.controller.DialogIcon;
import com.hypercube.util.javafx.controller.JavaFXSpringController;
import javafx.application.HostServices;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.stage.Window;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

/**
 * About box of the application: the logo, the installed version, the project page and the runtime.
 * <p>It reuses the visual language of the splash screen: the logo sits directly on the gradient of
 * the window, in a card with a shadow on the bottom right.</p>
 */
@Slf4j
@JavaFXSpringController
public class AboutDialogController extends DialogController<AboutDialog, Void> {
    private static final String PROJECT_URL = "https://github.com/hypercube-software/Audio-Workshops";
    private static final String PROJECT_LABEL = "github.com/hypercube-software/Audio-Workshops";

    /**
     * Version of the Maven build, replaced by the resource filtering.
     */
    @Value("${spring.application.version:}")
    String applicationVersion;
    /**
     * Number of the CI run that produced the build, {@code local} on a workstation, replaced by the
     * resource filtering.
     */
    @Value("${spring.application.build:}")
    String applicationBuild;
    /**
     * Version of the installed application, set by the launcher of the installers.
     */
    @Value("${jpackage.app-version:}")
    String packagedVersion;

    @FXML
    ImageView logo;
    @FXML
    Label version;
    @FXML
    Label runtime;
    @FXML
    Hyperlink githubLink;

    public static void show(Window owner) {
        var dialog = DialogController.buildDialog(AboutDialog.class, owner, DialogIcon.NONE, true);
        dialog.setTitle("About MIDI Preset Manager");
        dialog.showAndWait();
    }

    @Override
    public void onViewLoaded() {
        super.onViewLoaded();
        try (InputStream stream = AboutDialogController.class.getResourceAsStream("/icons/MidiPresetManager-logo.png")) {
            if (stream != null) {
                logo.setImage(new Image(stream));
            }
        } catch (IOException e) {
            log.warn("Unable to read the logo of the About box", e);
        }
        version.setText("Version " + displayVersion() + " (build " + buildNumber() + ")");
        githubLink.setText(PROJECT_LABEL);
        runtime.setText(runtimeDescription());
    }

    @FXML
    public void onOpenGithub() {
        HostServices hostServices = JavaFXApplication.getLauncherHostServices();
        if (hostServices == null) {
            log.warn("Unable to open {}, the host services are not available", PROJECT_URL);
            return;
        }
        hostServices.showDocument(PROJECT_URL);
    }

    @FXML
    public void onClose() {
        close();
    }

    /**
     * @return the version of the installed application when it is known, the version of the build
     * otherwise
     */
    private String displayVersion() {
        if (packagedVersion != null && !packagedVersion.isBlank()) {
            return packagedVersion;
        }
        if (applicationVersion != null && !applicationVersion.isBlank()) {
            return applicationVersion;
        }
        return "development";
    }

    /**
     * @return the number of the CI run that produced the build, {@code local} when the application
     * was built on a workstation
     */
    private String buildNumber() {
        return (applicationBuild == null || applicationBuild.isBlank())
                ? "local"
                : applicationBuild;
    }

    private String runtimeDescription() {
        String javaVersion = System.getProperty("java.version", "unknown");
        String javaFxVersion = javaFxVersion();
        return javaFxVersion == null
                ? "Java " + javaVersion
                : "Java " + javaVersion + " · JavaFX " + javaFxVersion;
    }

    /**
     * @return the version of the JavaFX runtime, read from the {@code javafx.properties} resource of
     * the toolkit, or {@code null} when the toolkit does not provide it
     */
    private String javaFxVersion() {
        try (InputStream stream = Platform.class.getResourceAsStream("/javafx.properties")) {
            if (stream == null) {
                return null;
            }
            Properties properties = new Properties();
            properties.load(stream);
            return properties.getProperty("javafx.version");
        } catch (IOException e) {
            log.debug("Unable to read the JavaFX version", e);
            return null;
        }
    }
}
