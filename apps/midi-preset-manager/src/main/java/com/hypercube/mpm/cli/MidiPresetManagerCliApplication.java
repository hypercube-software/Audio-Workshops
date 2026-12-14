package com.hypercube.mpm.cli;

import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.PropertySource;
import org.springframework.context.support.PropertySourcesPlaceholderConfigurer;

import java.util.Locale;

@Configuration
@PropertySource("classpath:application.properties")
@ComponentScan(basePackages = {"com.hypercube.mpm.cli", "com.hypercube.mpm.udp", "com.hypercube.mpm.config", "com.hypercube.workshop.midiworkshop.api"})
public class MidiPresetManagerCliApplication {

    @Bean
    static PropertySourcesPlaceholderConfigurer propertySourcesPlaceholderConfigurer() {
        return new PropertySourcesPlaceholderConfigurer();
    }

    public static void main(String[] args) {
        Locale.setDefault(new Locale("en"));
        if (args.length == 0 || !"listen".equals(args[0])) {
            System.err.println("Usage: mpm listen");
            return;
        }
        try (var context = new AnnotationConfigApplicationContext(MidiPresetManagerCliApplication.class)) {
            context.registerShutdownHook();
            context.getBean(ListenerCli.class)
                    .listen();
        } catch (Throwable e) {
            e.printStackTrace();
        }
    }

}
