package com.hypercube.mpm.javafx.bootstrap;

import com.hypercube.mpm.config.ConfigurationService;
import com.hypercube.mpm.javafx.event.StageReadyEvent;
import com.hypercube.mpm.javafx.widgets.MainWindow;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.image.Image;
import javafx.stage.Stage;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationContext;
import org.springframework.context.ApplicationListener;
import org.springframework.stereotype.Component;

import java.awt.SplashScreen;
import java.io.IOException;
import java.io.InputStream;
import java.util.List;

/**
 * This Spring event listener start JavaFX scene inside a spring context
 * <p>{@link FXMLLoader#setControllerFactory} is used to bring Spring inside JavaFX</p>
 * <p>In this way each controller will be a Spring bean annotated by @Component</p>
 */
@Slf4j
@Component
public class StageReadyListener implements ApplicationListener<StageReadyEvent> {
    /**
     * Window icon, also used by the task bar of the OS when the application runs outside an installer.
     */
    private static final List<String> ICONS = List.of(
            "/icons/MidiPresetManager-64.png",
            "/icons/MidiPresetManager-128.png",
            "/icons/MidiPresetManager-256.png");

    private final String applicationTitle;
    private final ApplicationContext applicationContext;
    private final ConfigurationService configurationService;

    public StageReadyListener(@Value("${spring.application.ui.title}") String applicationTitle, ApplicationContext applicationContext, ConfigurationService configurationService) {
        this.applicationTitle = applicationTitle;
        this.applicationContext = applicationContext;
        this.configurationService = configurationService;
    }

    @Override
    public void onApplicationEvent(StageReadyEvent stageReadyEvent) {
        Stage stage = stageReadyEvent.getStage();
        JavaFXApplication.mainStage = stage;
        addIcons(stage);
        MainWindow mainWindow = new MainWindow();
        StartupLog.mark("main window built");
        Scene scene = new Scene(mainWindow);
        stage.setScene(scene);
        stage.sizeToScene();
        stage.setTitle(this.applicationTitle);
        stage.show();
        StartupLog.mark("window shown");
        closeSplash();
    }

    /**
     * Close the splash screen shown by the JVM launcher ({@code -splash:}). It was displayed before
     * the application started, so the user sees the logo while Spring and the device library load.
     * <p>Nothing to do when the application runs from the IDE or from a plain JAR: the splash only
     * exists when the launcher passes {@code -splash:}.</p>
     */
    private void closeSplash() {
        try {
            SplashScreen splash = SplashScreen.getSplashScreen();
            if (splash == null) {
                log.debug("No JVM splash screen to close");
                return;
            }
            splash.close();
            StartupLog.mark("splash closed");
        } catch (UnsupportedOperationException e) {
            // AWT may stay headless when the application is embedded or when the runtime has no
            // splash support: the splash then disappears with the process, which is harmless.
            log.debug("The JVM splash screen is not available", e);
        }
    }

    private void addIcons(Stage stage) {
        for (String icon : ICONS) {
            try (InputStream stream = StageReadyListener.class.getResourceAsStream(icon)) {
                if (stream == null) {
                    log.warn("Icon not found: {}", icon);
                    continue;
                }
                stage.getIcons()
                        .add(new Image(stream));
            } catch (IOException e) {
                log.warn("Unable to read the icon {}", icon, e);
            }
        }
    }
}
