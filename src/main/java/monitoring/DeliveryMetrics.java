package monitoring;

import io.micrometer.core.instrument.Counter;
import io.micrometer.prometheusmetrics.PrometheusConfig;
import io.micrometer.prometheusmetrics.PrometheusMeterRegistry;

public final class DeliveryMetrics {

    private static final PrometheusMeterRegistry REGISTRY =
            new PrometheusMeterRegistry(
                    PrometheusConfig.DEFAULT
            );

    private static final Counter OPERATIONS =
            Counter.builder("delivery_operations")
                    .description("Total delivery operations")
                    .register(REGISTRY);

    private static final Counter SUCCESS =
            Counter.builder("delivery_operations_success")
                    .description("Successful delivery operations")
                    .register(REGISTRY);

    private static final Counter ERRORS =
            Counter.builder("delivery_operations_error")
                    .description("Failed delivery operations")
                    .register(REGISTRY);

    private static final Counter CREATED =
            Counter.builder("deliveries_created")
                    .description("Successfully created deliveries")
                    .register(REGISTRY);

    private static final Counter INVALID_STATUS =
            Counter.builder("delivery_invalid_status")
                    .description("Invalid delivery status changes")
                    .register(REGISTRY);

    private DeliveryMetrics() {
    }

    public static void operation() {
        OPERATIONS.increment();
    }

    public static void success() {
        SUCCESS.increment();
    }

    public static void error() {
        ERRORS.increment();
    }

    public static void deliveryCreated() {
        CREATED.increment();
    }

    public static void invalidStatus() {
        INVALID_STATUS.increment();
    }

    public static String scrape() {
        return REGISTRY.scrape();
    }
}