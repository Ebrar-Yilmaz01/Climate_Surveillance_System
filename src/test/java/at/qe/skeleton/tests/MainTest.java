package at.qe.skeleton.tests;

import at.qe.skeleton.Main;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.springframework.boot.SpringApplication;
import org.springframework.context.ConfigurableApplicationContext;

/**
 * Tests for {@link Main} startup helpers.
 */
class MainTest {

    @Test
    void runDelegatesToSpringApplication() {
        try (MockedStatic<SpringApplication> mocked = Mockito.mockStatic(SpringApplication.class)) {
            String[] args = new String[] {"--spring.main.web-application-type=none"};
            ConfigurableApplicationContext context = Mockito.mock(ConfigurableApplicationContext.class);
            mocked.when(() -> SpringApplication.run(Main.class, args)).thenReturn(context);

            ConfigurableApplicationContext result = Main.run(args);

            Assertions.assertSame(context, result);
        }
    }

    @Test
    void mainCanCloseContextWhenFlagged() {
        System.setProperty("app.close-on-start", "true");
        try (MockedStatic<SpringApplication> mocked = Mockito.mockStatic(SpringApplication.class)) {
            ConfigurableApplicationContext context = Mockito.mock(ConfigurableApplicationContext.class);
            mocked.when(() -> SpringApplication.run(Mockito.eq(Main.class), Mockito.any(String[].class)))
                .thenReturn(context);

            Main.main(new String[] {"--spring.main.web-application-type=none"});

            Mockito.verify(context).close();
        } finally {
            System.clearProperty("app.close-on-start");
        }
    }
}
