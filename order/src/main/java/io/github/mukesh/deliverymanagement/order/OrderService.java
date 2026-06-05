package io.github.mukesh.deliverymanagement.order;

import io.github.mukesh.deliverymanagement.common.exception.ResourceNotFoundException;
import io.github.mukesh.deliverymanagement.common.service.BaseService;
import io.github.mukesh.deliverymanagement.inventory.Inventory;
import io.github.mukesh.deliverymanagement.inventory.InventoryPersistence;
import io.github.mukesh.deliverymanagement.location.Location;
import io.github.mukesh.deliverymanagement.location.LocationService;
import io.github.mukesh.deliverymanagement.product.Product;
import io.github.mukesh.deliverymanagement.product.ProductPersistence;
import io.github.mukesh.deliverymanagement.shift.Shift;
import io.github.mukesh.deliverymanagement.shift.ShiftPersistence;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.Comparator;
import java.util.List;

@Service
public class OrderService extends BaseService {

    @Autowired
    private OrderPersistence orderPersistence;

    @Autowired
    private ShiftPersistence shiftPersistence;

    @Autowired
    private LocationService locationService;

    @Autowired
    private ProductPersistence productPersistence;

    @Autowired
    private InventoryPersistence inventoryPersistence;

    @Transactional(readOnly = true)
    public Page<Order> findAll(Pageable pageable) {
        return orderPersistence.findAll(pageable);
    }

    @Transactional(readOnly = true)
    public Order findById(Long id) {
        return orderPersistence.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Order", id));
    }

    @Transactional(readOnly = true)
    public List<Order> findByShiftId(Long shiftId) {
        return orderPersistence.findByShiftId(shiftId);
    }

    @Transactional(readOnly = true)
    public List<Order> findByDriverId(Long driverId) {
        return orderPersistence.findByDriverId(driverId);
    }

    @Transactional(readOnly = true)
    public List<DriverShiftScheduleDto> getDriverSchedule(Long driverId) {
        return shiftPersistence.findByDriverId(driverId).stream()
                .sorted(Comparator.comparing(Shift::getShiftDate))
                .map(shift -> DriverShiftScheduleDto.from(shift, orderPersistence.findByShiftId(shift.getId())))
                .toList();
    }

    @Transactional
    public Order start(Long id, Long currentUserId, boolean isAdmin) {
        Order order = findById(id);
        assertOwnerOrAdmin(order.getShift().getDriver().getUser().getId(), currentUserId, isAdmin);
        if (order.getStatus() != OrderStatus.PENDING) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Only PENDING orders can be started");
        }
        order.start();
        return orderPersistence.save(order);
    }

    @Transactional
    public Order create(Long shiftId, Long locationId, Order order) {
        Shift shift = shiftPersistence.findById(shiftId)
                .orElseThrow(() -> new ResourceNotFoundException("Shift", shiftId));
        Location location = locationService.findById(locationId);

        // Resolve each item's productId to a Product entity
        for (OrderItem item : order.getItems()) {
            Long productId = item.getProductId();
            Product product = productPersistence.findById(productId)
                    .orElseThrow(() -> new ResourceNotFoundException("Product", productId));
            item.assignProduct(product);
        }

        order.assignTo(shift, location);
        return orderPersistence.save(order);
    }

    @Transactional
    public Order complete(Long id, Long currentUserId, boolean isAdmin) {
        Order order = findById(id);
        assertOwnerOrAdmin(order.getShift().getDriver().getUser().getId(), currentUserId, isAdmin);
        if (order.getStatus() != OrderStatus.IN_PROGRESS) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Only IN_PROGRESS orders can be completed");
        }
        order.complete();

        // Increase inventory at destination for each delivered item
        for (OrderItem item : order.getItems()) {
            if (item.getDeliveredQuantity() == null) continue;
            List<Inventory> inv = inventoryPersistence.findByLocationId(order.getLocation().getId());
            inv.stream()
                    .filter(i -> i.getProduct().getId().equals(item.getProduct().getId()))
                    .findFirst()
                    .ifPresent(i -> {
                        i.restock(item.getDeliveredQuantity());
                        inventoryPersistence.save(i);
                    });
        }

        return orderPersistence.save(order);
    }

    @Transactional
    public Order fail(Long id, String reason, Long currentUserId, boolean isAdmin) {
        Order order = findById(id);
        assertOwnerOrAdmin(order.getShift().getDriver().getUser().getId(), currentUserId, isAdmin);
        if (order.getStatus() != OrderStatus.IN_PROGRESS) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Only IN_PROGRESS orders can be failed");
        }
        order.fail(reason);
        return orderPersistence.save(order);
    }

}
