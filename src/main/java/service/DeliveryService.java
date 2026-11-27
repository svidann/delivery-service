package service;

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

    public DeliveryService(DeliveryRepository repository) {
        this.repository = repository;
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

            delivery.setCourier(courier);

            updateStatus(
                    delivery,
                    DeliveryStatus.ASSIGNED
            );

            DeliveryMetrics.success();

            logger.info(
                    "Курьер успешно назначен"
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