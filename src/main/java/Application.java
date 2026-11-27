import com.sun.net.httpserver.HttpServer;
import model.Courier;
import model.Customer;
import model.Delivery;
import model.DeliveryStatus;
import model.Package;
import monitoring.MetricsServer;
import repository.DeliveryRepository;
import repository.InMemoryDeliveryRepository;
import service.DeliveryService;

import java.io.IOException;
import java.util.Scanner;

public class Application {

    public static void main(String[] args)
            throws IOException {

        // Запуск HTTP-сервера для Prometheus
        HttpServer server = MetricsServer.start();

        DeliveryRepository repository =
                new InMemoryDeliveryRepository();

        DeliveryService service =
                new DeliveryService(repository);

        Customer customer =
                new Customer(
                        1,
                        "Анна",
                        "+375291234567"
                );

        Courier courier =
                new Courier(
                        1,
                        "Иван"
                );

        Package packageItem =
                new Package(
                        1,
                        "Документы",
                        0.5
                );

        Delivery delivery = null;

        int deliveryId = 1;

        try (Scanner scanner = new Scanner(System.in)) {

            boolean running = true;

            while (running) {

                System.out.println();
                System.out.println("=== СЛУЖБА ДОСТАВКИ ===");
                System.out.println("1. Создать доставку");
                System.out.println("2. Назначить курьера");
                System.out.println("3. Получить посылку");
                System.out.println("4. Отправить посылку");
                System.out.println("5. Завершить доставку");
                System.out.println("6. Отменить доставку");
                System.out.println("7. Некорректное изменение статуса");
                System.out.println("8. Показать текущий статус");
                System.out.println("0. Выход");
                System.out.print("Выберите действие: ");

                if (!scanner.hasNextLine()) {
                    break;
                }

                String choice = scanner.nextLine();

                if ("0".equals(choice)) {
                    running = false;
                    continue;
                }

                try {

                    // Создание новой доставки
                    if ("1".equals(choice)) {

                        delivery = service.createDelivery(
                                deliveryId++,
                                packageItem,
                                customer
                        );

                        System.out.println(
                                "Статус после создания: "
                                        + delivery.getStatus()
                        );

                        continue;
                    }

                    if (delivery == null) {

                        System.out.println(
                                "Сначала создайте доставку"
                        );

                        continue;
                    }

                    switch (choice) {

                        // Назначение курьера
                        case "2":

                            service.assignCourier(
                                    delivery,
                                    courier
                            );

                            System.out.println(
                                    "Статус после назначения курьера: "
                                            + delivery.getStatus()
                            );

                            break;

                        // Получение посылки
                        case "3":

                            service.changeStatus(
                                    delivery,
                                    DeliveryStatus.PICKED_UP
                            );

                            System.out.println(
                                    "Статус после получения посылки: "
                                            + delivery.getStatus()
                            );

                            break;

                        // Отправка посылки
                        case "4":

                            service.changeStatus(
                                    delivery,
                                    DeliveryStatus.IN_TRANSIT
                            );

                            System.out.println(
                                    "Статус во время доставки: "
                                            + delivery.getStatus()
                            );

                            break;

                        // Завершение доставки
                        case "5":

                            service.changeStatus(
                                    delivery,
                                    DeliveryStatus.DELIVERED
                            );

                            System.out.println(
                                    "Статус после доставки: "
                                            + delivery.getStatus()
                            );

                            break;

                        // Отмена доставки
                        case "6":

                            service.cancelDelivery(delivery);

                            System.out.println(
                                    "Статус после отмены: "
                                            + delivery.getStatus()
                            );

                            break;

                        // Проверка недопустимого перехода
                        case "7":

                            System.out.println(
                                    "Проверка недопустимого перехода:"
                            );

                            service.changeStatus(
                                    delivery,
                                    DeliveryStatus.CREATED
                            );

                            break;

                        // Просмотр текущего статуса
                        case "8":

                            System.out.println(
                                    "Текущий статус доставки: "
                                            + delivery.getStatus()
                            );

                            break;

                        default:

                            System.out.println(
                                    "Неизвестная команда"
                            );

                            break;
                    }

                } catch (RuntimeException e) {

                    System.out.println(
                            "Ошибка: " + e.getMessage()
                    );
                }
            }

        } finally {

            // Остановка HTTP-сервера при выходе
            server.stop(0);

            System.out.println(
                    "Приложение завершено"
            );
        }
    }
}