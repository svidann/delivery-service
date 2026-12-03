package config;

import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ApplicationConfig {

    private static final Logger logger =
            LoggerFactory.getLogger(ApplicationConfig.class);

    private final String environment;
    private final String applicationName;
    private final int maxCourierOrders;
    private final BigDecimal baseDeliveryCost;

    private ApplicationConfig(Properties properties) {

        environment = requireProperty(
                properties,
                "app.environment"
        );

        if (!environment.equals("dev")
                && !environment.equals("test")) {

            throw new IllegalArgumentException(
                    "Неподдерживаемое окружение: "
                            + environment
            );
        }

        applicationName = properties.getProperty(
                "app.name",
                "DeliveryService"
        );

        String maxOrders = requireProperty(
                properties,
                "courier.max.orders"
        );

        try {
            maxCourierOrders = Integer.parseInt(maxOrders);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(
                    "courier.max.orders должен быть целым числом",
                    e
            );
        }

        if (maxCourierOrders <= 0) {
            throw new IllegalArgumentException(
                    "courier.max.orders должен быть больше нуля"
            );
        }

        String baseCost = requireProperty(
                properties,
                "delivery.base.cost"
        );

        try {
            baseDeliveryCost = new BigDecimal(baseCost);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(
                    "delivery.base.cost должен быть числом",
                    e
            );
        }

        if (baseDeliveryCost.signum() < 0) {
            throw new IllegalArgumentException(
                    "delivery.base.cost не может быть отрицательным"
            );
        }
    }

    public static ApplicationConfig load() {

        String configPath =
                System.getProperty("app.config");

        if (configPath == null || configPath.isBlank()) {
            configPath = System.getenv("APP_CONFIG");
        }

        if (configPath == null || configPath.isBlank()) {
            configPath = "config/dev.properties";
        }

        return load(configPath);
    }

    public static ApplicationConfig load(String configPath) {

        Properties properties = new Properties();

        logger.info(
                "Загрузка конфигурации: {}",
                configPath
        );

        try (InputStream input =
                     Files.newInputStream(Path.of(configPath))) {

            properties.load(input);

            ApplicationConfig config =
                    new ApplicationConfig(properties);

            logger.info(
                    "Конфигурация успешно загружена. Окружение: {}",
                    config.getEnvironment()
            );

            return config;

        } catch (IOException e) {

            logger.error(
                    "Не удалось открыть файл конфигурации: {}",
                    configPath
            );

            throw new IllegalArgumentException(
                    "Файл конфигурации недоступен: " + configPath,
                    e
            );

        } catch (IllegalArgumentException e) {

            logger.error(
                    "Ошибка конфигурации: {}",
                    e.getMessage()
            );

            throw e;
        }
    }

    private static String requireProperty(
            Properties properties,
            String key) {

        String value = properties.getProperty(key);

        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(
                    "Отсутствует обязательный параметр: " + key
            );
        }

        return value.trim();
    }

    public String getEnvironment() {
        return environment;
    }

    public String getApplicationName() {
        return applicationName;
    }

    public int getMaxCourierOrders() {
        return maxCourierOrders;
    }

    public BigDecimal getBaseDeliveryCost() {
        return baseDeliveryCost;
    }
}