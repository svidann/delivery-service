package service;

import config.ApplicationConfig;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.List;
import monitoring.DeliveryMetrics;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import model.Courier;
import model.Customer;
import model.Delivery;
import model.DeliveryStatus;
import model.Package;
import repository.DeliveryRepository;

public class DeliveryService {

    private static final Logger logger =
            LoggerFactory.getLogger(DeliveryService.class);

    private final DeliveryRepository repository;

    private final ApplicationConfig config;

    private final List<Delivery> assignedDeliveries =
            new ArrayList<>();

    // Конструктор для совместимости с предыдущими ЛР
    public DeliveryService(DeliveryRepository repository) {

        this(repository, ApplicationConfig.load());
    }

    // Конструктор с передачей конфигурации
    public DeliveryService(
            DeliveryRepository repository,
            ApplicationConfig config) {

        this.repository = repository;
        this.config = config;
    }

    // Создание доставки
    public Delivery createDelivery(
            int deliveryId,
            Package packageItem,
            Customer customer) {

        DeliveryMetrics.operation();

        try {
            Delivery delivery =
                    new Delivery(
                            deliveryId,
                            packageItem,
                            customer
                    );

            repository.save(delivery);

            DeliveryMetrics.success();
            DeliveryMetrics.deliveryCreated();

            logger.info(
                    "Успешно создана доставка с ID {}",
                    deliveryId
            );

            return delivery;

        } catch (RuntimeException e) {

            DeliveryMetrics.error();

            logger.error(
                    "Ошибка при сохранении доставки с ID {}",
                    deliveryId,
                    e
            );

            throw e;
        }
    }

    // Назначение курьера
    public void assignCourier(
            Delivery delivery,
            Courier courier) {

        DeliveryMetrics.operation();

        try {
            if (courier == null) {
                throw new IllegalArgumentException(
                        "Курьер не может быть пустым"
                );
            }

            if (delivery.getStatus()
                    != DeliveryStatus.CREATED) {

                throw new IllegalStateException(
                        "Курьера можно назначить только для новой доставки"
                );
            }

            // Проверка лимита заказов курьера
            checkCourierLimit(courier);

            delivery.setCourier(courier);

            updateStatus(
                    delivery,
                    DeliveryStatus.ASSIGNED
            );

            // Добавление доставки в список назначенных
            assignedDeliveries.add(delivery);

            DeliveryMetrics.success();

            logger.info(
                    "Курьер успешно назначен"
            );

            logger.info(
                    "Активных заказов курьера: {} из {}",
                    getActiveCourierOrders(courier),
                    config.getMaxCourierOrders()
            );

        } catch (RuntimeException e) {

            DeliveryMetrics.error();

            logger.warn(
                    "Ошибка назначения курьера: {}",
                    e.getMessage()
            );

            throw e;
        }
    }

    // Подсчет активных заказов курьера
    public long getActiveCourierOrders(Courier courier) {

        return assignedDeliveries.stream()
                .filter(delivery ->
                        delivery.getCourier() != null)
                .filter(delivery ->
                        delivery.getCourier().getId()
                                == courier.getId())
                .filter(delivery ->
                        delivery.getStatus()
                                != DeliveryStatus.DELIVERED)
                .filter(delivery ->
                        delivery.getStatus()
                                != DeliveryStatus.CANCELLED)
                .count();
    }

    // Проверка максимального количества заказов
    private void checkCourierLimit(Courier courier) {

        long activeOrders =
                getActiveCourierOrders(courier);

        if (activeOrders >= config.getMaxCourierOrders()) {

            logger.warn(
                    "Достигнут лимит заказов курьера. "
                            + "Активных заказов: {}, лимит: {}",
                    activeOrders,
                    config.getMaxCourierOrders()
            );

            throw new IllegalStateException(
                    "Достигнут максимальный лимит заказов курьера: "
                            + config.getMaxCourierOrders()
            );
        }
    }

    // Расчет базовой стоимости доставки
    public BigDecimal calculateDeliveryCost() {

        DeliveryMetrics.operation();

        try {
            BigDecimal cost =
                    config.getBaseDeliveryCost();

            logger.info(
                    "Рассчитана базовая стоимость доставки: {} BYN",
                    cost
            );

            DeliveryMetrics.success();

            return cost;

        } catch (RuntimeException e) {

            DeliveryMetrics.error();

            logger.error(
                    "Ошибка расчета стоимости доставки",
                    e
            );

            throw e;
        }
    }

    // Переназначение доставки другому курьеру
    public void reassignCourier(
            Delivery delivery,
            Courier newCourier,
            String providedToken) {

        DeliveryMetrics.operation();

        try {

            // Проверка секретного ключа
            validateAdminToken(providedToken);

            if (newCourier == null) {

                throw new IllegalArgumentException(
                        "Новый курьер не может быть пустым"
                );
            }

            if (delivery.getStatus()
                    != DeliveryStatus.ASSIGNED) {

                throw new IllegalStateException(
                        "Переназначение разрешено только "
                                + "для статуса ASSIGNED"
                );
            }

            if (delivery.getCourier() != null
                    && delivery.getCourier().getId()
                            == newCourier.getId()) {

                throw new IllegalArgumentException(
                        "Этот курьер уже назначен"
                );
            }

            // Проверка лимита нового курьера
            checkCourierLimit(newCourier);

            // Переназначение доставки
            delivery.setCourier(newCourier);

            if (!assignedDeliveries.contains(delivery)) {
                assignedDeliveries.add(delivery);
            }

            DeliveryMetrics.success();

            logger.info(
                    "Заказ успешно переназначен другому курьеру"
            );

            logger.info(
                    "Активных заказов нового курьера: {} из {}",
                    getActiveCourierOrders(newCourier),
                    config.getMaxCourierOrders()
            );

        } catch (RuntimeException e) {

            DeliveryMetrics.error();

            logger.warn(
                    "Ошибка переназначения курьера: {}",
                    e.getMessage()
            );

            throw e;
        }
    }

    // Проверка секретного ключа администратора
    private void validateAdminToken(String providedToken) {

        String expectedToken =
                System.getenv("DELIVERY_ADMIN_TOKEN");

        if (expectedToken == null
                || expectedToken.isBlank()
                || providedToken == null
                || providedToken.isBlank()) {

            throw new SecurityException(
                    "Не предоставлен ключ доступа"
            );
        }

        boolean validToken = MessageDigest.isEqual(
                expectedToken.getBytes(StandardCharsets.UTF_8),
                providedToken.getBytes(StandardCharsets.UTF_8)
        );

        if (!validToken) {

            throw new SecurityException(
                    "Недействительный ключ доступа"
            );
        }
    }

    // Изменение статуса доставки
    public void changeStatus(
            Delivery delivery,
            DeliveryStatus newStatus) {

        DeliveryMetrics.operation();

        try {
            updateStatus(delivery, newStatus);

            DeliveryMetrics.success();

        } catch (RuntimeException e) {

            DeliveryMetrics.error();

            throw e;
        }
    }

    // Внутренняя логика изменения статуса
    private void updateStatus(
            Delivery delivery,
            DeliveryStatus newStatus) {

        DeliveryStatus currentStatus =
                delivery.getStatus();

        logger.info(
                "Запрошено изменение статуса доставки. "
                        + "Текущий статус: {}, новый статус: {}",
                currentStatus,
                newStatus
        );

        if (!isValidTransition(
                currentStatus,
                newStatus)) {

            DeliveryMetrics.invalidStatus();

            logger.warn(
                    "Некорректный переход статуса доставки: {} -> {}",
                    currentStatus,
                    newStatus
            );

            throw new IllegalStateException(
                    "Недопустимый переход статуса: "
                            + currentStatus
                            + " -> "
                            + newStatus
            );
        }

        delivery.setStatus(newStatus);

        logger.info(
                "Статус доставки успешно изменен на {}",
                newStatus
        );
    }

    // Отмена доставки
    public void cancelDelivery(Delivery delivery) {

        DeliveryMetrics.operation();

        try {
            DeliveryStatus currentStatus =
                    delivery.getStatus();

            if (currentStatus != DeliveryStatus.CREATED
                    && currentStatus != DeliveryStatus.ASSIGNED) {

                DeliveryMetrics.invalidStatus();

                throw new IllegalStateException(
                        "Отменить можно только новую доставку "
                                + "или доставку с назначенным курьером"
                );
            }

            delivery.setStatus(
                    DeliveryStatus.CANCELLED
            );

            DeliveryMetrics.success();

            logger.info(
                    "Доставка успешно отменена"
            );

        } catch (RuntimeException e) {

            DeliveryMetrics.error();

            logger.warn(
                    "Ошибка отмены доставки: {}",
                    e.getMessage()
            );

            throw e;
        }
    }

    // Проверка допустимости перехода между статусами
    private boolean isValidTransition(
            DeliveryStatus currentStatus,
            DeliveryStatus newStatus) {

        if (currentStatus == DeliveryStatus.CREATED) {
            return newStatus == DeliveryStatus.ASSIGNED;
        }

        if (currentStatus == DeliveryStatus.ASSIGNED) {
            return newStatus == DeliveryStatus.PICKED_UP;
        }

        if (currentStatus == DeliveryStatus.PICKED_UP) {
            return newStatus == DeliveryStatus.IN_TRANSIT;
        }

        if (currentStatus == DeliveryStatus.IN_TRANSIT) {
            return newStatus == DeliveryStatus.DELIVERED;
        }

        return false;
    }
}