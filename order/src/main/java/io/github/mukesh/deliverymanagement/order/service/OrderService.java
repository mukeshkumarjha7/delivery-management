package io.github.mukesh.deliverymanagement.order.service;

import io.github.mukesh.deliverymanagement.common.exception.ResourceNotFoundException;
import io.github.mukesh.deliverymanagement.common.service.BaseService;
import io.github.mukesh.deliverymanagement.inventory.models.Inventory;
import io.github.mukesh.deliverymanagement.inventory.service.InventoryService;
import io.github.mukesh.deliverymanagement.location.models.Location;
import io.github.mukesh.deliverymanagement.location.service.LocationService;
import io.github.mukesh.deliverymanagement.order.dto.CoLoadOpportunity;
import io.github.mukesh.deliverymanagement.order.dto.DriverShiftScheduleDto;
import io.github.mukesh.deliverymanagement.order.dto.VehicleAssignment;
import io.github.mukesh.deliverymanagement.order.models.OrderStatus;
import io.github.mukesh.deliverymanagement.order.models.Order;
import io.github.mukesh.deliverymanagement.order.models.OrderItem;
import io.github.mukesh.deliverymanagement.order.persistence.OrderPersistence;
import io.github.mukesh.deliverymanagement.product.models.Product;
import io.github.mukesh.deliverymanagement.product.service.ProductService;
import io.github.mukesh.deliverymanagement.shift.models.Shift;
import io.github.mukesh.deliverymanagement.shift.service.ShiftService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.ArrayList;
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
    public Order create(Long shiftId, Long sourceLocationId, Long destinationLocationId, Order order) {
        Shift shift = shiftService.findById(shiftId);
        Location destination = locationService.findById(destinationLocationId);
        List<Inventory> sourceInventory = inventoryService.findByLocationId(sourceLocationId);

        for (OrderItem item : order.getItems()) {
            Long productId = item.getProductId();
            Product product = productService.findById(productId);
            item.assignProduct(product);

            Inventory srcInv = sourceInventory.stream()
                    .filter(inv -> inv.getProduct().getId().equals(productId))
                    .findFirst()
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST,
                            "Product " + productId + " is not available at source location"));

            if (srcInv.getQuantityGallons().compareTo(item.getAssignedQuantity()) < 0) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Insufficient quantity for product " + productId + " at source location: " +
                        "available " + srcInv.getQuantityGallons() + ", requested " + item.getAssignedQuantity());
            }
        }

        order.assignTo(shift, destination);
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

    /**
     * Plans how to distribute a single product's quantity across vehicles.
     *
     * Strategy (in priority order):
     *   1. Fill co-load candidates first — vehicles already en route to the same
     *      destination carrying the same product, with spare capacity remaining.
     *      This maximises utilisation of in-flight vehicles.
     *   2. Use fresh shifts (each must have a vehicle assigned) for whatever
     *      quantity remains after co-loading.
     *
     * Callers are responsible for pre-computing coLoadCandidates (e.g. by querying
     * active orders to the same destination+product and computing remainingCapacity
     * = vehicleCapacity − alreadyAllocated).
     *
     * Throws 400 if the combined vehicle capacity is not enough to cover requestedQuantity.
     */
    public List<VehicleAssignment> planVehicleAssignments(
            BigDecimal requestedQuantity,
            List<CoLoadOpportunity> coLoadCandidates,
            List<Shift> freshShifts) {

        List<VehicleAssignment> assignments = new ArrayList<>();
        BigDecimal remaining = requestedQuantity;

        // Step 1: co-load — fill existing in-route vehicles before touching fresh ones
        for (CoLoadOpportunity opp : coLoadCandidates) {
            if (remaining.compareTo(BigDecimal.ZERO) <= 0) break;
            BigDecimal toLoad = remaining.min(opp.remainingCapacity());
            if (toLoad.compareTo(BigDecimal.ZERO) > 0) {
                assignments.add(new VehicleAssignment(opp.shiftId(), toLoad));
                remaining = remaining.subtract(toLoad);
            }
        }

        // Step 2: fresh vehicles — each may carry up to its own capacity
        for (Shift shift : freshShifts) {
            if (remaining.compareTo(BigDecimal.ZERO) <= 0) break;
            BigDecimal capacity = shift.getVehicle().getCapacity();
            BigDecimal toLoad = remaining.min(capacity);
            assignments.add(new VehicleAssignment(shift.getId(), toLoad));
            remaining = remaining.subtract(toLoad);
        }

        if (remaining.compareTo(BigDecimal.ZERO) > 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Insufficient vehicles available; still unassigned: " + remaining);
        }

        return assignments;
    }

    @Transactional
    public void delete(Long id) {
        findById(id);
        orderPersistence.delete(id);
    }

}
