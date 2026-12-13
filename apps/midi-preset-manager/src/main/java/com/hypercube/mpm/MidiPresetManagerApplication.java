package com.hypercube.mpm;

import com.hypercube.mpm.cli.MidiPresetManagerCliApplication;
import com.hypercube.mpm.config.MpmFolders;
import com.hypercube.mpm.javafx.bootstrap.JavaFXApplication;
import com.hypercube.mpm.javafx.bootstrap.StartupLog;
import javafx.application.Application;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;

import java.io.File;
import java.util.Locale;

@SpringBootApplication
@ComponentScan({"com.hypercube.mpm", "com.hypercube.workshop.midiworkshop.api", "com.hypercube.util.javafx"})
public class MidiPresetManagerApplication {

    /**
     * The JavaFX application is not a shell. Spring Shell 4 registers a startup runner that
     * executes the command given on the command line and logs an error when there is none,
     * so it is replaced by a no-op runner.
     */
    @Bean
    ApplicationRunner springShellApplicationRunner() {
        return args -> {
        };
    }


    public static void main(String[] args) {
        StartupLog.mark("main");
        Locale.setDefault(new Locale("en"));
        // The log file follows the user data folder, which is read-only only when it is not defined
        try {
            System.setProperty("mpm.log.folder", MpmFolders.getLogFile()
                    .getParentFile()
                    .getAbsolutePath());
        } catch (RuntimeException e) {
            System.setProperty("mpm.log.folder", ".");
        }
        try {
            if (args.length != 0) {
                String configFile = args[0];
                System.out.println("MPM argument: " + configFile);
                File f = new File(configFile);
                if (f.exists()) {
                    System.setProperty("mpm-config", configFile);
                    Application.launch(JavaFXApplication.class, args);
                } else {
                    MidiPresetManagerCliApplication.main(args);
                }
            } else {
                Application.launch(JavaFXApplication.class, args);
            }
        } catch (Throwable e) {
            e.printStackTrace();
        }
    }

}
