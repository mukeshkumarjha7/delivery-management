package io.github.mukesh.deliverymanagement.module.order;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface OrderRepository extends JpaRepository<Order, Long> {

    List<Order> findByDriverId(Long driverId);

    List<Order> findByVehicleId(Long vehicleId);

    List<Order> findByStatus(OrderStatus status);
}
