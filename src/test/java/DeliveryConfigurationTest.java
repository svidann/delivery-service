import config.ApplicationConfig;
import java.math.BigDecimal;
import model.Courier;
import model.Customer;
import model.Delivery;
import model.DeliveryStatus;
import model.Package;
import org.junit.jupiter.api.Test;
import repository.InMemoryDeliveryRepository;
import service.DeliveryService;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

public class DeliveryConfigurationTest {

    private final Customer customer =
            new Customer(1, "Анна", "+375291234567");

    private final Courier courier =
            new Courier(1, "Иван");

    private final Package packageItem =
            new Package(1, "Документы", 0.5);

    @Test
    void testDevCourierLimit() {

        DeliveryService service = createService("dev");

        for (int i = 1; i <= 2; i++) {

            Delivery delivery =
                    service.createDelivery(
                            i,
                            packageItem,
                            customer
                    );

            service.assignCourier(delivery, courier);
        }

        Delivery thirdDelivery =
                service.createDelivery(
                        3,
                        packageItem,
                        customer
                );

        assertThrows(
                IllegalStateException.class,
                () -> service.assignCourier(
                        thirdDelivery,
                        courier
                )
        );

        assertEquals(
                2L,
                service.getActiveCourierOrders(courier)
        );

        assertEquals(
                DeliveryStatus.CREATED,
                thirdDelivery.getStatus()
        );
    }

    @Test
    void testTestCourierLimit() {

        DeliveryService service = createService("test");

        for (int i = 1; i <= 4; i++) {

            Delivery delivery =
                    service.createDelivery(
                            i,
                            packageItem,
                            customer
                    );

            service.assignCourier(delivery, courier);
        }

        Delivery fifthDelivery =
                service.createDelivery(
                        5,
                        packageItem,
                        customer
                );

        assertThrows(
                IllegalStateException.class,
                () -> service.assignCourier(
                        fifthDelivery,
                        courier
                )
        );

        assertEquals(
                4L,
                service.getActiveCourierOrders(courier)
        );
    }

    @Test
    void testDevDeliveryCost() {

        DeliveryService service = createService("dev");

        assertEquals(
                new BigDecimal("5.00"),
                service.calculateDeliveryCost()
        );
    }

    @Test
    void testTestDeliveryCost() {

        DeliveryService service = createService("test");

        assertEquals(
                new BigDecimal("10.00"),
                service.calculateDeliveryCost()
        );
    }

    @Test
    void testReassignmentWithoutToken() {

        DeliveryService service = createService("dev");

        Delivery delivery =
                service.createDelivery(
                        1,
                        packageItem,
                        customer
                );

        service.assignCourier(delivery, courier);

        Courier newCourier =
                new Courier(2, "Алексей");

        assertThrows(
                SecurityException.class,
                () -> service.reassignCourier(
                        delivery,
                        newCourier,
                        null
                )
        );

        assertEquals(courier, delivery.getCourier());
    }

    @Test
    void testCancelledOrderReleasesLimit() {

        DeliveryService service = createService("dev");

        Delivery delivery =
                service.createDelivery(
                        1,
                        packageItem,
                        customer
                );

        service.assignCourier(delivery, courier);

        assertEquals(
                1L,
                service.getActiveCourierOrders(courier)
        );

        service.cancelDelivery(delivery);

        assertEquals(
                0L,
                service.getActiveCourierOrders(courier)
        );
    }

    private DeliveryService createService(
            String environment) {

        ApplicationConfig config =
                ApplicationConfig.load(
                        "config/" + environment + ".properties"
                );

        return new DeliveryService(
                new InMemoryDeliveryRepository(),
                config
        );
    }
}