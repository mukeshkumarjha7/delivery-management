package io.github.mukesh.deliverymanagement.module.order;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface OrderRepository extends JpaRepository<Order, Long> {

    List<Order> findByShiftId(Long shiftId);

    List<Order> findByShift_DriverId(Long driverId);

    List<Order> findByStatus(OrderStatus status);
}
