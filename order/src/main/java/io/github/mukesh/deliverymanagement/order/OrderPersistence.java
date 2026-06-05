package io.github.mukesh.deliverymanagement.order;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Optional;

public interface OrderPersistence {

    Page<Order> findAll(Pageable pageable);

    Optional<Order> findById(Long id);

    List<Order> findByShiftId(Long shiftId);

    List<Order> findByDriverId(Long driverId);

    List<Order> findByStatus(OrderStatus status);

    Order save(Order order);

    void delete(Long id);
}
