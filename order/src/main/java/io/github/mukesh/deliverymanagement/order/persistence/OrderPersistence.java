package io.github.mukesh.deliverymanagement.order.persistence;

import io.github.mukesh.deliverymanagement.order.models.Order;
import io.github.mukesh.deliverymanagement.order.models.OrderStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface OrderPersistence {

    Page<Order> findAll(Pageable pageable);

    Optional<Order> findById(Long id);

    List<Order> findByShiftId(Long shiftId);

    /** Batch fetch orders for multiple shifts — used to avoid N+1 in driver schedule view. */
    List<Order> findByShiftIds(List<Long> shiftIds);

    List<Order> findByDriverId(Long driverId);

    List<Order> findByStatus(OrderStatus status);

    List<Order> findByDate(LocalDate date);

    boolean hasActiveOrderForDriver(Long driverId);

    Order save(Order order);

    void delete(Long id);
}
