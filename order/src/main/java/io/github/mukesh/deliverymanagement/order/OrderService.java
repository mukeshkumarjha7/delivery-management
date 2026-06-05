package io.github.mukesh.deliverymanagement.order;

import io.github.mukesh.deliverymanagement.common.exception.ResourceNotFoundException;
import io.github.mukesh.deliverymanagement.common.service.BaseService;
import io.github.mukesh.deliverymanagement.inventory.models.Inventory;
import io.github.mukesh.deliverymanagement.inventory.service.InventoryService;
import io.github.mukesh.deliverymanagement.location.models.Location;
import io.github.mukesh.deliverymanagement.location.service.LocationService;
import io.github.mukesh.deliverymanagement.product.Product;
import io.github.mukesh.deliverymanagement.product.ProductService;
import io.github.mukesh.deliverymanagement.shift.models.Shift;
import io.github.mukesh.deliverymanagement.shift.service.ShiftService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.Comparator;
import java.util.List;

@Service
public class OrderService extends BaseService {

    @Autowired
    private OrderPersistence orderPersistence;

    @Autowired
    private ShiftService shiftService;

    @Autowired
    private LocationService locationService;

    @Autowired
    private ProductService productService;

    @Autowired
    private InventoryService inventoryService;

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
        return shiftService.findByDriverId(driverId).stream()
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
        Shift shift = shiftService.findById(shiftId);
        Location location = locationService.findById(locationId);

        // Resolve each item's productId to a Product entity
        for (OrderItem item : order.getItems()) {
            Long productId = item.getProductId();
            Product product = productService.findById(productId);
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

        boolean hasUnrecorded = order.getItems().stream()
                .anyMatch(item -> item.getDeliveredQuantity() == null);
        if (hasUnrecorded) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "All items must have a delivered quantity recorded before completing");
        }

        order.complete();

        // Increase inventory at destination — goes through InventoryService so the ledger is written
        List<Inventory> locationInventory = inventoryService.findByLocationId(order.getLocation().getId());
        for (OrderItem item : order.getItems()) {
            locationInventory.stream()
                    .filter(i -> i.getProduct().getId().equals(item.getProduct().getId()))
                    .findFirst()
                    .ifPresent(inv -> inventoryService.restock(
                            inv.getId(),
                            item.getDeliveredQuantity(),
                            "Order #" + order.getId() + " delivery completed"));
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

    @Transactional
    public void delete(Long id) {
        findById(id);
        orderPersistence.delete(id);
    }

}
