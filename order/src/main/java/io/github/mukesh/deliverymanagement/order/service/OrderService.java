package io.github.mukesh.deliverymanagement.order.service;

import io.github.mukesh.deliverymanagement.allocation.service.AllocationService;
import io.github.mukesh.deliverymanagement.common.exception.ResourceNotFoundException;
import io.github.mukesh.deliverymanagement.common.service.BaseService;
import io.github.mukesh.deliverymanagement.inventory.models.Inventory;
import io.github.mukesh.deliverymanagement.inventory.service.InventoryService;
import io.github.mukesh.deliverymanagement.location.models.Location;
import io.github.mukesh.deliverymanagement.location.service.LocationService;
import io.github.mukesh.deliverymanagement.order.dto.DriverShiftScheduleDto;
import io.github.mukesh.deliverymanagement.order.dto.OrderCreateDto;
import io.github.mukesh.deliverymanagement.order.models.Order;
import io.github.mukesh.deliverymanagement.order.models.OrderItem;
import io.github.mukesh.deliverymanagement.order.models.OrderStatus;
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

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class OrderService extends BaseService {

    @Autowired private OrderPersistence orderPersistence;
    @Autowired private AllocationService allocationService;
    @Autowired private ShiftService shiftService;
    @Autowired private LocationService locationService;
    @Autowired private ProductService productService;
    @Autowired private InventoryService inventoryService;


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
    public List<Order> findByDate(java.time.LocalDate date) {
        return orderPersistence.findByDate(date);
    }

    @Transactional(readOnly = true)
    public List<Order> findPending() {
        return orderPersistence.findByStatus(OrderStatus.PENDING);
    }

    @Transactional(readOnly = true)
    public List<DriverShiftScheduleDto> getDriverSchedule(Long driverId) {
        List<Shift> shifts = shiftService.findByDriverId(driverId).stream()
                .sorted(Comparator.comparing(Shift::getShiftDate))
                .toList();
        if (shifts.isEmpty()) return List.of();

        List<Long> shiftIds = shifts.stream().map(Shift::getId).toList();
        Map<Long, List<Order>> ordersByShift = orderPersistence.findByShiftIds(shiftIds).stream()
                .collect(Collectors.groupingBy(o -> o.getShift().getId()));

        return shifts.stream()
                .map(shift -> DriverShiftScheduleDto.from(
                        shift, ordersByShift.getOrDefault(shift.getId(), List.of())))
                .toList();
    }

    /**
     * Creates a customer order request.
     *
     * Validates that source, destination and all products exist.
     * Does NOT check inventory quantity or route availability — those are
     * validated at dispatch time so order creation always succeeds.
     */
    /**
     * Creates a customer order request in PENDING status.
     *
     * Validates that source, destination and all products exist.
     * Does NOT check inventory quantity or route availability — those are
     * validated at dispatch time so order creation always succeeds.
     *
     * Phase 2: a background job / queue will fetch PENDING orders and call
     * DispatchService.dispatch(orderId) automatically instead of the caller
     * driving dispatch inline after creation.
     */
    @Transactional
    public Order create(OrderCreateDto dto) {
        Location source = locationService.findByName(dto.sourceName());
        Location destination = locationService.findByName(dto.destinationName());

        List<OrderItem> items = dto.items().stream()
                .map(item -> {
                    Product product = productService.findById(item.productId());
                    return new OrderItem(product, item.assignedQuantity());
                })
                .toList();

        return orderPersistence.save(new Order(source, destination,
                dto.requestedDate(), dto.requestedStartTime(), dto.requestedEndTime(), items));
    }

    /**
     * Called by OrderController after dispatch succeeds.
     * Links the primary driver's shift to the order and advances status to DISPATCHED.
     */
    @Transactional
    public Order markDispatched(Long orderId, Long shiftId) {
        Order order = findById(orderId);
        if (order.getStatus() != OrderStatus.PENDING) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Order " + orderId + " is not PENDING (status: " + order.getStatus() + ")");
        }
        Shift shift = shiftId != null ? shiftService.findById(shiftId) : null;
        order.markDispatched(shift);
        return orderPersistence.save(order);
    }

    /**
     * Driver confirms physical loading of goods onto the vehicle.
     * Marks all allocations for the order's primary shift as LOADED.
     * Order status remains DISPATCHED — driver calls /start once they depart.
     */
    @Transactional
    public Order load(Long id, Long currentUserId, boolean isAdmin) {
        Order order = findById(id);
        if (order.getStatus() != OrderStatus.DISPATCHED) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Only DISPATCHED orders can be marked as loaded");
        }
        if (order.getShift() != null) {
            assertOwnerOrAdmin(order.getShift().getDriver().getUser().getId(), currentUserId, isAdmin);
            allocationService.markAllLoadedByShiftId(order.getShift().getId());
        } else {
            assertAdmin(isAdmin);
        }
        return order;
    }

    @Transactional
    public Order start(Long id, Long currentUserId, boolean isAdmin) {
        Order order = findById(id);
        if (order.getStatus() != OrderStatus.DISPATCHED) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Only DISPATCHED orders can be started");
        }
        if (order.getShift() != null) {
            assertOwnerOrAdmin(order.getShift().getDriver().getUser().getId(), currentUserId, isAdmin);
        } else {
            assertAdmin(isAdmin);
        }
        order.start();
        return orderPersistence.save(order);
    }

    @Transactional
    public Order complete(Long id, Long currentUserId, boolean isAdmin) {
        Order order = findById(id);
        if (order.getStatus() != OrderStatus.IN_PROGRESS) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Only IN_PROGRESS orders can be completed");
        }
        if (order.getShift() != null) {
            assertOwnerOrAdmin(order.getShift().getDriver().getUser().getId(), currentUserId, isAdmin);
        } else {
            assertAdmin(isAdmin);
        }

        boolean hasUnrecorded = order.getItems().stream()
                .anyMatch(item -> item.getDeliveredQuantity() == null);
        if (hasUnrecorded) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "All items must have a delivered quantity recorded before completing");
        }

        order.complete();

        List<Inventory> locationInventory = inventoryService.findByLocationId(
                order.getDestinationLocation().getId());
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
        if (order.getStatus() != OrderStatus.IN_PROGRESS) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Only IN_PROGRESS orders can be failed");
        }
        if (order.getShift() != null) {
            assertOwnerOrAdmin(order.getShift().getDriver().getUser().getId(), currentUserId, isAdmin);
        } else {
            assertAdmin(isAdmin);
        }
        order.fail(reason);

        // Return all allocations for the primary shift so source inventory is restocked.
        if (order.getShift() != null) {
            allocationService.returnAllByShiftId(order.getShift().getId());
        }

        return orderPersistence.save(order);
    }

    @Transactional
    public void delete(Long id) {
        findById(id);
        orderPersistence.delete(id);
    }

    // ── helpers ──────────────────────────────────────────────────────────────

    private void assertAdmin(boolean isAdmin) {
        if (!isAdmin) throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                "Admin access required");
    }
}
