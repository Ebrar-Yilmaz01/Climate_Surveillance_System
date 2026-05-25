package at.qe.skeleton;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.web.servlet.support.SpringBootServletInitializer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.context.ConfigurableApplicationContext;

/**
 * Spring boot application. Execute maven with <code>mvn spring-boot:run</code>
 * to start this web application.
 *
 * This class is part of the skeleton project provided for students of the
 * course "Software Engineering" offered by the University of Innsbruck.
 *
 * Scheduling is enabled to support background health monitoring jobs.
 */
@SpringBootApplication
@EnableMethodSecurity(prePostEnabled = true)
@EnableScheduling
public class Main extends SpringBootServletInitializer {

    public static ConfigurableApplicationContext run(String[] args) {
        return SpringApplication.run(Main.class, args);
    }

    public static void main(String[] args) {
        ConfigurableApplicationContext context = run(args);
        if (Boolean.getBoolean("app.close-on-start")) {
            context.close();
        }
    }
}
