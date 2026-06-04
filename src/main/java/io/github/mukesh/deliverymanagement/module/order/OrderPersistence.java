package io.github.mukesh.deliverymanagement.module.order;

import java.util.List;
import java.util.Optional;

public interface OrderPersistence {

    List<Order> findAll();

    Optional<Order> findById(Long id);

    List<Order> findByShiftId(Long shiftId);

    List<Order> findByDriverId(Long driverId);

    List<Order> findByStatus(OrderStatus status);

    Order save(Order order);
}
