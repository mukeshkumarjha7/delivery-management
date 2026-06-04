package io.github.mukesh.deliverymanagement.module.order;

import java.util.List;
import java.util.Optional;

public interface OrderPersistence {

    List<Order> findAll();

    Optional<Order> findById(Long id);

    List<Order> findByDriverId(Long driverId);

    List<Order> findByVehicleId(Long vehicleId);

    List<Order> findByStatus(OrderStatus status);

    Order save(Order order);
}
