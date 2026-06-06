package io.github.mukesh.deliverymanagement.order.service;

import io.github.mukesh.deliverymanagement.common.service.ShiftCompletionPolicy;
import io.github.mukesh.deliverymanagement.order.models.OrderStatus;
import io.github.mukesh.deliverymanagement.order.models.Order;
import io.github.mukesh.deliverymanagement.order.persistence.OrderPersistence;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Component
public class OrderShiftCompletionPolicy implements ShiftCompletionPolicy {

    @Autowired
    private OrderPersistence orderPersistence;

    @Override
    public void validate(Long shiftId) {
        List<Order> orders = orderPersistence.findByShiftId(shiftId);

        long inProgress = orders.stream()
                .filter(o -> o.getStatus() == OrderStatus.IN_PROGRESS)
                .count();
        if (inProgress > 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    inProgress + " order(s) still IN_PROGRESS — complete or fail them before ending the shift");
        }

        // Auto-fail any orders the driver never started
        orders.stream()
                .filter(o -> o.getStatus() == OrderStatus.PENDING)
                .forEach(o -> {
                    o.fail("Shift ended before delivery was started");
                    orderPersistence.save(o);
                });
    }
}
