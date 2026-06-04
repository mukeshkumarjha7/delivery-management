package io.github.mukesh.deliverymanagement.module.order;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public class OrderPersistenceImpl implements OrderPersistence {

    @Autowired
    private OrderRepository orderRepository;

    @Override
    public List<Order> findAll() {
        return orderRepository.findAll();
    }

    @Override
    public Optional<Order> findById(Long id) {
        return orderRepository.findById(id);
    }

    @Override
    public List<Order> findByShiftId(Long shiftId) {
        return orderRepository.findByShiftId(shiftId);
    }

    @Override
    public List<Order> findByDriverId(Long driverId) {
        return orderRepository.findByShift_DriverId(driverId);
    }

    @Override
    public List<Order> findByStatus(OrderStatus status) {
        return orderRepository.findByStatus(status);
    }

    @Override
    public Order save(Order order) {
        return orderRepository.save(order);
    }
}
