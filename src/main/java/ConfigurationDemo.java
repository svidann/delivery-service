import config.ApplicationConfig;
import model.Courier;
import model.Customer;
import model.Delivery;
import model.Package;
import repository.DeliveryRepository;
import repository.InMemoryDeliveryRepository;
import service.DeliveryService;

public class ConfigurationDemo {

    public static void main(String[] args) {

        ApplicationConfig config =
                ApplicationConfig.load();

        DeliveryRepository repository =
                new InMemoryDeliveryRepository();

        DeliveryService service =
                new DeliveryService(repository, config);

        System.out.println();
        System.out.println("=== КОНФИГУРАЦИЯ ПРИЛОЖЕНИЯ ===");

        System.out.println(
                "Окружение: " + config.getEnvironment()
        );

        System.out.println(
                "Приложение: " + config.getApplicationName()
        );

        System.out.println(
                "Лимит заказов курьера: "
                        + config.getMaxCourierOrders()
        );

        System.out.println(
                "Стоимость доставки: "
                        + service.calculateDeliveryCost()
                        + " BYN"
        );

        Customer customer =
                new Customer(1, "Анна", "+375291234567");

        Courier courier =
                new Courier(1, "Иван");

        Courier secondCourier =
                new Courier(2, "Алексей");

        Package packageItem =
                new Package(1, "Документы", 0.5);

        Delivery firstDelivery = null;

        System.out.println();
        System.out.println("=== ПРОВЕРКА ЛИМИТА ===");

        for (int i = 1; i <= 5; i++) {

            Delivery delivery =
                    service.createDelivery(
                            i,
                            packageItem,
                            customer
                    );

            try {

                service.assignCourier(delivery, courier);

                if (firstDelivery == null) {
                    firstDelivery = delivery;
                }

                System.out.println(
                        "Заказ №" + i
                                + " успешно назначен"
                );

            } catch (IllegalStateException e) {

                System.out.println(
                        "Заказ №" + i
                                + " отклонен: "
                                + e.getMessage()
                );
            }
        }

        System.out.println(
                "Активных заказов курьера: "
                        + service.getActiveCourierOrders(courier)
        );

        System.out.println();
        System.out.println("=== ПРОВЕРКА СЕКРЕТА ===");

        if (firstDelivery == null) {
            throw new IllegalStateException(
                    "Нет доставки для переназначения"
            );
        }

        try {

            service.reassignCourier(
                    firstDelivery,
                    secondCourier,
                    null
            );

            throw new IllegalStateException(
                    "Операция без токена не была заблокирована"
            );

        } catch (SecurityException e) {

            System.out.println(
                    "Операция без токена отклонена"
            );
        }

        String token =
                System.getenv("DELIVERY_ADMIN_TOKEN");

        boolean requireSecret =
                Boolean.getBoolean("app.requireSecret");

        if (token != null && !token.isBlank()) {

            service.reassignCourier(
                    firstDelivery,
                    secondCourier,
                    token
            );

            System.out.println(
                    "Переназначение успешно выполнено"
            );

            System.out.println(
                    "Заказов у первого курьера: "
                            + service.getActiveCourierOrders(courier)
            );

            System.out.println(
                    "Заказов у второго курьера: "
                            + service.getActiveCourierOrders(secondCourier)
            );

        } else if (requireSecret) {

            throw new IllegalStateException(
                    "Обязательный тестовый секрет отсутствует"
            );

        } else {

            System.out.println(
                    "Тестовый секрет не передан"
            );
        }

        System.out.println();
        System.out.println("Проверка конфигурации завершена");
    }
}