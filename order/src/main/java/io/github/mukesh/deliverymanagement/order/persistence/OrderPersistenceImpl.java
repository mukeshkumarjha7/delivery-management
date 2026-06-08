package io.github.mukesh.deliverymanagement.order.persistence;

import io.github.mukesh.deliverymanagement.order.models.Order;
import io.github.mukesh.deliverymanagement.order.models.OrderStatus;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public class OrderPersistenceImpl implements OrderPersistence {

    @Autowired
    private OrderRepository orderRepository;

    @Override
    public Page<Order> findAll(Pageable pageable) {
        return orderRepository.findAllWithDetails(pageable);
    }

    @Override
    public Optional<Order> findById(Long id) {
        return orderRepository.findByIdWithDetails(id);
    }

    @Override
    public List<Order> findByShiftId(Long shiftId) {
        return orderRepository.findByShiftId(shiftId);
    }

    @Override
    public List<Order> findByShiftIds(List<Long> shiftIds) {
        return shiftIds.isEmpty() ? List.of() : orderRepository.findByShiftIdIn(shiftIds);
    }

    @Override
    public List<Order> findByDriverId(Long driverId) {
        return orderRepository.findByDriverIdWithDetails(driverId);
    }

    @Override
    public List<Order> findByStatus(OrderStatus status) {
        return orderRepository.findByStatusWithDetails(status);
    }

    @Override
    public List<Order> findByDate(LocalDate date) {
        return orderRepository.findByRequestedDateWithDetails(date);
    }

    @Override
    public boolean hasActiveOrderForDriver(Long driverId) {
        return orderRepository.existsByShift_DriverIdAndStatus(driverId, OrderStatus.IN_PROGRESS);
    }

    @Override
    public Order save(Order order) {
        return orderRepository.save(order);
    }

    @Override
    public void delete(Long id) {
        orderRepository.deleteById(id);
    }
}
