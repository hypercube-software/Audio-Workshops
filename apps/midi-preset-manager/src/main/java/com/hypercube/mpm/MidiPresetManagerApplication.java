package com.hypercube.mpm;

import com.hypercube.mpm.api.RemoteControlWebConfig;
import com.hypercube.mpm.cli.MidiPresetManagerCliApplication;
import com.hypercube.mpm.config.MpmDataFolder;
import com.hypercube.mpm.javafx.bootstrap.JavaFXApplication;
import com.hypercube.mpm.javafx.bootstrap.StartupLog;
import javafx.application.Application;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.FilterType;
import org.springframework.context.annotation.PropertySource;
import org.springframework.context.support.PropertySourcesPlaceholderConfigurer;

import java.io.File;
import java.util.Locale;

@Configuration
@PropertySource("classpath:application.properties")
@ComponentScan(basePackages = {"com.hypercube.mpm", "com.hypercube.workshop.midiworkshop.api", "com.hypercube.util.javafx"},
        excludeFilters = {
                @ComponentScan.Filter(type = FilterType.ASSIGNABLE_TYPE, classes = MidiPresetManagerCliApplication.class),
                // Registered in the child web context only, not in the JavaFX application context
                @ComponentScan.Filter(type = FilterType.ASSIGNABLE_TYPE, classes = RemoteControlWebConfig.class)
        })
public class MidiPresetManagerApplication {

    @Bean
    static PropertySourcesPlaceholderConfigurer propertySourcesPlaceholderConfigurer() {
        return new PropertySourcesPlaceholderConfigurer();
    }

    public static void main(String[] args) {
        Locale.setDefault(new Locale("en"));
        // The log file follows the user data folder, so the property must be set before the first
        // logger is created: when Logback configures itself it reads mpm.log.folder once. MpmDataFolder
        // has no logger on purpose; StartupLog.mark("main") below is what initializes Logback.
        try {
            File logFolder = MpmDataFolder.getLogFile()
                    .getParentFile();
            if (logFolder != null && !logFolder.exists()) {
                logFolder.mkdirs();
            }
            System.setProperty("mpm.log.folder", logFolder == null ? "." : logFolder.getAbsolutePath());
        } catch (RuntimeException e) {
            System.setProperty("mpm.log.folder", ".");
        }
        StartupLog.mark("main");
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
        // Workaround for a JDK/CoreMIDI bug on macOS: once a MIDI input was opened, the JVM keeps
        // a non-daemon "Java Sound MidiInDevice Thread" blocked in native nGetMessages. That
        // thread survives Transmitter.close() and MidiDevice.close(), so without an explicit exit
        // the JVM waits forever even though all MIDI ports are closed.
        // Application.launch() only returns after JavaFXApplication.stop() has closed the MIDI
        // router and ports and the Spring context, so every cleanup step has already run here.
        System.exit(0);
    }

}
