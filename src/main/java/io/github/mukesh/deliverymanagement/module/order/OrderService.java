package io.github.mukesh.deliverymanagement.module.order;

import io.github.mukesh.deliverymanagement.common.exception.ResourceNotFoundException;
import io.github.mukesh.deliverymanagement.module.driver.Driver;
import io.github.mukesh.deliverymanagement.module.driver.DriverPersistence;
import io.github.mukesh.deliverymanagement.module.vehicle.Vehicle;
import io.github.mukesh.deliverymanagement.module.vehicle.VehiclePersistence;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class OrderService {

    @Autowired
    private OrderPersistence orderPersistence;

    @Autowired
    private DriverPersistence driverPersistence;

    @Autowired
    private VehiclePersistence vehiclePersistence;

    @Transactional(readOnly = true)
    public List<Order> findAll() {
        return orderPersistence.findAll();
    }

    @Transactional(readOnly = true)
    public Order findById(Long id) {
        return orderPersistence.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Order", id));
    }

    @Transactional(readOnly = true)
    public List<Order> findByDriverId(Long driverId) {
        return orderPersistence.findByDriverId(driverId);
    }

    @Transactional
    public Order create(Long driverId, Long vehicleId, Order order) {
        Driver driver = driverPersistence.findById(driverId)
                .orElseThrow(() -> new ResourceNotFoundException("Driver", driverId));
        Vehicle vehicle = vehiclePersistence.findById(vehicleId)
                .orElseThrow(() -> new ResourceNotFoundException("Vehicle", vehicleId));
        order.assignTo(driver, vehicle);
        return orderPersistence.save(order);
    }

    @Transactional
    public Order complete(Long id) {
        Order order = findById(id);
        if (order.getStatus() != OrderStatus.IN_PROGRESS) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Only IN_PROGRESS orders can be completed");
        }
        order.complete();
        return orderPersistence.save(order);
    }

}
