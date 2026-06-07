package io.github.mukesh.deliverymanagement.order.persistence;

import io.github.mukesh.deliverymanagement.order.models.Order;
import io.github.mukesh.deliverymanagement.order.models.OrderStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface OrderRepository extends JpaRepository<Order, Long> {

    List<Order> findByShiftId(Long shiftId);

    List<Order> findByShiftIdIn(List<Long> shiftIds);

    List<Order> findByShift_DriverId(Long driverId);

    List<Order> findByStatus(OrderStatus status);

    List<Order> findByRequestedDate(java.time.LocalDate requestedDate);

    boolean existsByShift_DriverIdAndStatus(Long driverId, OrderStatus status);
}
