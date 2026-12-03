import config.ApplicationConfig;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class ApplicationConfigTest {

    @TempDir
    Path tempDir;

    @Test
    void testDevConfiguration() {

        ApplicationConfig config =
                ApplicationConfig.load(
                        "config/dev.properties"
                );

        assertEquals("dev", config.getEnvironment());
        assertEquals(2, config.getMaxCourierOrders());

        assertEquals(
                new BigDecimal("5.00"),
                config.getBaseDeliveryCost()
        );
    }

    @Test
    void testTestConfiguration() {

        ApplicationConfig config =
                ApplicationConfig.load(
                        "config/test.properties"
                );

        assertEquals("test", config.getEnvironment());
        assertEquals(4, config.getMaxCourierOrders());

        assertEquals(
                new BigDecimal("10.00"),
                config.getBaseDeliveryCost()
        );
    }

    @Test
    void testInvalidNumber() throws IOException {

        Path file = createConfig(
                "app.environment=dev\n"
                        + "courier.max.orders=abc\n"
                        + "delivery.base.cost=5.00\n"
        );

        IllegalArgumentException exception =
                assertThrows(
                        IllegalArgumentException.class,
                        () -> ApplicationConfig.load(file.toString())
                );

        assertTrue(
                exception.getMessage()
                        .contains("courier.max.orders")
        );
    }

    @Test
    void testMissingProperty() throws IOException {

        Path file = createConfig(
                "app.environment=dev\n"
                        + "delivery.base.cost=5.00\n"
        );

        IllegalArgumentException exception =
                assertThrows(
                        IllegalArgumentException.class,
                        () -> ApplicationConfig.load(file.toString())
                );

        assertTrue(
                exception.getMessage()
                        .contains("Отсутствует обязательный параметр")
        );
    }

    @Test
    void testNegativeCourierLimit() throws IOException {

        Path file = createConfig(
                "app.environment=dev\n"
                        + "courier.max.orders=-2\n"
                        + "delivery.base.cost=5.00\n"
        );

        IllegalArgumentException exception =
                assertThrows(
                        IllegalArgumentException.class,
                        () -> ApplicationConfig.load(file.toString())
                );

        assertTrue(
                exception.getMessage()
                        .contains("больше нуля")
        );
    }

    @Test
    void testNegativeDeliveryCost() throws IOException {

        Path file = createConfig(
                "app.environment=dev\n"
                        + "courier.max.orders=2\n"
                        + "delivery.base.cost=-5.00\n"
        );

        IllegalArgumentException exception =
                assertThrows(
                        IllegalArgumentException.class,
                        () -> ApplicationConfig.load(file.toString())
                );

        assertTrue(
                exception.getMessage()
                        .contains("не может быть отрицательным")
        );
    }

    @Test
    void testUnsupportedEnvironment() throws IOException {

        Path file = createConfig(
                "app.environment=unknown\n"
                        + "courier.max.orders=2\n"
                        + "delivery.base.cost=5.00\n"
        );

        IllegalArgumentException exception =
                assertThrows(
                        IllegalArgumentException.class,
                        () -> ApplicationConfig.load(file.toString())
                );

        assertTrue(
                exception.getMessage()
                        .contains("Неподдерживаемое окружение")
        );
    }

    @Test
    void testMissingFile() {

        Path file = tempDir.resolve("missing.properties");

        IllegalArgumentException exception =
                assertThrows(
                        IllegalArgumentException.class,
                        () -> ApplicationConfig.load(file.toString())
                );

        assertTrue(
                exception.getMessage()
                        .contains("Файл конфигурации недоступен")
        );
    }

    private Path createConfig(String content)
            throws IOException {

        Path file =
                tempDir.resolve("config.properties");

        Files.writeString(file, content);

        return file;
    }
}