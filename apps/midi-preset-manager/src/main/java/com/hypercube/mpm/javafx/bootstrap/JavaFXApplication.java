package com.hypercube.mpm.javafx.bootstrap;

import com.hypercube.mpm.MidiPresetManagerApplication;
import com.hypercube.mpm.api.RemoteControlApiService;
import com.hypercube.mpm.app.RemoteAccessService;
import com.hypercube.mpm.app.SonoBusClientService;
import com.hypercube.mpm.javafx.event.StageReadyEvent;
import com.hypercube.mpm.midi.MidiRouter;
import com.hypercube.mpm.model.MainModel;
import com.hypercube.util.javafx.controller.ControllerHelper;
import javafx.animation.PauseTransition;
import javafx.application.Application;
import javafx.application.HostServices;
import javafx.application.Platform;
import javafx.scene.layout.Pane;
import javafx.scene.text.Font;
import javafx.stage.Stage;
import javafx.util.Duration;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;

import java.net.URL;
import java.net.URLDecoder;

/**
 * This class bring Spring and JavaFX together using an {@link AnnotationConfigApplicationContext}
 * <p>This class can't be managed by Spring but {@link StageReadyListener} is
 * <p>The application context is passed to the {@link ControllerHelper} that will crete controller beans for all widgets</p>
 */
@Slf4j
public class JavaFXApplication extends Application {
    @Getter
    static Stage mainStage;
    /**
     * Services of the JavaFX launcher, used to open the project page from the About box.
     */
    @Getter
    private static HostServices launcherHostServices;
    private ConfigurableApplicationContext applicationContext;

    @Override
    public void init() throws Exception {
        StartupLog.mark("JavaFX toolkit ready");
        applicationContext = new AnnotationConfigApplicationContext(MidiPresetManagerApplication.class);
        StartupLog.mark("Spring context ready");
        ControllerHelper.setNonSceneBuilderLaunch(true);
        ControllerHelper.setSpringContext(applicationContext);
    }

    @Override
    public void start(Stage primaryStage) throws Exception {
        //loadFont("fonts/Roboto-Medium.ttf");
        launcherHostServices = getHostServices();
        applicationContext.publishEvent(new StageReadyEvent(primaryStage));
        scheduleStartupExit();
    }

    /**
     * Close the application a few milliseconds after the window is shown when {@code mpm.startup.exit}
     * is set, in milliseconds. The packaging scripts use it to record the AOT cache with a real startup
     * and to smoke-test an installation.
     */
    private void scheduleStartupExit() {
        long exitAfterMs = Long.getLong("mpm.startup.exit", 0);
        if (exitAfterMs <= 0) {
            return;
        }
        PauseTransition delay = new PauseTransition(Duration.millis(exitAfterMs));
        delay.setOnFinished(event -> {
            StartupLog.mark("startup exit");
            Platform.exit();
        });
        delay.play();
    }

    @Override
    public void stop() throws Exception {
        // Detach the scene before closing the Spring context: a final JavaFX layout pulse must
        // not create new cells/controllers while the context is already closed.
        detachMainScene();
        try {
            applicationContext.getBean(RemoteControlApiService.class)
                    .stop();
            applicationContext.getBean(SonoBusClientService.class)
                    .stop();
            applicationContext.getBean(RemoteAccessService.class)
                    .stop();
            MidiRouter midiRouter = applicationContext.getBeanFactory()
                    .getBean(MidiRouter.class);
            midiRouter.terminate();
            MainModel.getObservableInstance()
                    .getDeviceStates()
                    .values()
                    .forEach(s -> {
                        try {
                            if (s.getMidiOutPort() != null) {
                                s.getMidiOutPort()
                                        .close();
                            }
                        } catch (Exception e) {
                            log.error("Unexpected error", e);
                        }
                    });
        } finally {
            applicationContext.close();
            Platform.exit();
        }
    }

    private void detachMainScene() {
        try {
            if (mainStage != null) {
                mainStage.hide();
                if (mainStage.getScene() != null) {
                    mainStage.getScene()
                            .setRoot(new Pane());
                }
            }
        } catch (RuntimeException e) {
            log.debug("Unable to detach the main scene before shutdown", e);
        }
    }

    private void loadFont(String fontPath) {
        URL fontUrl = getClass().getClassLoader()
                .getResource(fontPath);
        if (fontUrl != null) {
            String filepath = URLDecoder.decode(fontUrl.toExternalForm());
            Font loadedFont = Font.loadFont(filepath, 10);
            if (loadedFont != null) {
                log.info("Font " + filepath + " loaded, family: " + loadedFont.getFamily());
            } else {
                log.error("Failed to load font from: " + filepath);
            }
        } else {
            log.error("Font not fount:" + fontPath);
        }
    }

}
