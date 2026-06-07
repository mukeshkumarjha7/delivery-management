package io.github.mukesh.deliverymanagement.order.controller;

import io.github.mukesh.deliverymanagement.common.controller.AuthenticatedApiController;
import io.github.mukesh.deliverymanagement.common.response.ApiResponse;
import io.github.mukesh.deliverymanagement.common.response.PagedResponse;
import io.github.mukesh.deliverymanagement.consignment.dto.DispatchRequestDto;
import io.github.mukesh.deliverymanagement.consignment.dto.DispatchResultDto;
import io.github.mukesh.deliverymanagement.consignment.dto.OrderLocationDto;
import io.github.mukesh.deliverymanagement.consignment.service.DispatchService;
import io.github.mukesh.deliverymanagement.consignment.service.DriverLocationService;
import io.github.mukesh.deliverymanagement.order.dto.DriverShiftScheduleDto;
import io.github.mukesh.deliverymanagement.order.dto.OrderCreateDto;
import io.github.mukesh.deliverymanagement.order.models.Order;
import io.github.mukesh.deliverymanagement.order.service.OrderService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/orders")
public class OrderController extends AuthenticatedApiController {

    @Autowired private OrderService orderService;
    @Autowired private DispatchService dispatchService;
    @Autowired private DriverLocationService driverLocationService;

    /**
     * GET /api/orders                      — paginated list of all orders
     * GET /api/orders?date=2026-06-07      — orders for a specific requested date (flat list)
     */
    @GetMapping
    public ResponseEntity<?> findAll(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(defaultValue = "0") int pageNumber,
            @RequestParam(defaultValue = "10") int offset) {
        if (date != null) {
            return ResponseEntity.ok(ApiResponse.ok(orderService.findByDate(date)));
        }
        return ResponseEntity.ok(ApiResponse.ok(
                PagedResponse.of(orderService.findAll(PageRequest.of(pageNumber, offset)))));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<Order>> findById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(orderService.findById(id)));
    }

    @GetMapping("/driver/{driverId}")
    public ResponseEntity<ApiResponse<List<Order>>> findByDriver(@PathVariable Long driverId) {
        return ResponseEntity.ok(ApiResponse.ok(orderService.findByDriverId(driverId)));
    }

    @GetMapping("/driver/{driverId}/schedule")
    public ResponseEntity<ApiResponse<List<DriverShiftScheduleDto>>> driverSchedule(@PathVariable Long driverId) {
        return ResponseEntity.ok(ApiResponse.ok(orderService.getDriverSchedule(driverId)));
    }

    @GetMapping("/pending")
    public ResponseEntity<ApiResponse<List<Order>>> pending() {
        return ResponseEntity.ok(ApiResponse.ok(orderService.findPending()));
    }

    /**
     * POST /api/orders
     *
     * Creates a customer delivery request and dispatches it immediately.
     * Validates source, destination and products exist, then allocates drivers/vehicles.
     * Returns the full dispatch result (trip assignments per leg).
     *
     * Phase 2: remove the dispatch call here; POST /api/orders creates the PENDING order
     * and a background job picks it up by calling POST /api/orders/{id}/dispatch.
     */
    @PostMapping
    public ResponseEntity<ApiResponse<DispatchResultDto>> create(
            HttpServletRequest request,
            @RequestBody OrderCreateDto dto) {
        assertAdmin(request);
        Order order = orderService.create(dto);
        DispatchResultDto result = dispatchService.dispatch(toDispatchRequest(order));
        orderService.markDispatched(order.getId(), primaryShiftId(result));
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.created(result));
    }

    /**
     * POST /api/orders/{id}/dispatch
     *
     * Dispatches an existing PENDING order — useful for manual re-dispatch or retry.
     *
     * Phase 2: a background job polls GET /api/orders/pending and calls this endpoint
     * automatically for each PENDING order instead of requiring admin intervention.
     */
    @PostMapping("/{id}/dispatch")
    public ResponseEntity<ApiResponse<DispatchResultDto>> dispatch(
            HttpServletRequest request,
            @PathVariable Long id) {
        assertAdmin(request);
        Order order = orderService.findById(id);
        DispatchResultDto result = dispatchService.dispatch(toDispatchRequest(order));
        orderService.markDispatched(id, primaryShiftId(result));
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.created(result));
    }

    /**
     * POST /api/orders/{id}/load
     *
     * Driver confirms goods are physically loaded onto the vehicle.
     * Marks all allocations for the order's primary shift as LOADED.
     * Order status stays DISPATCHED — call /start once the vehicle departs.
     */
    @PostMapping("/{id}/load")
    public ResponseEntity<ApiResponse<Order>> load(
            HttpServletRequest request,
            @PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok("Order loaded",
                orderService.load(id, currentUserId(request), isAdmin(request))));
    }

    /**
     * GET /api/orders/{id}/location
     *
     * Returns the current geographic location of the order based on its active trip.
     * source = GPS        — live position from Redis GPS buffer.
     * source = IN_TRANSIT — trip active but no GPS signal; shows departure location.
     * source = DELIVERED  — trip completed; shows delivery destination.
     * source = UNKNOWN    — no trip found.
     */
    @GetMapping("/{id}/location")
    public ResponseEntity<ApiResponse<OrderLocationDto>> location(@PathVariable Long id) {
        orderService.findById(id); // validates order exists
        return ResponseEntity.ok(ApiResponse.ok(driverLocationService.getOrderLocation(id)));
    }

    @PostMapping("/{id}/start")
    public ResponseEntity<ApiResponse<Order>> start(
            HttpServletRequest request,
            @PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok("Order started",
                orderService.start(id, currentUserId(request), isAdmin(request))));
    }

    @PostMapping("/{id}/complete")
    public ResponseEntity<ApiResponse<Order>> complete(
            HttpServletRequest request,
            @PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok("Order completed",
                orderService.complete(id, currentUserId(request), isAdmin(request))));
    }

    @PostMapping("/{id}/fail")
    public ResponseEntity<ApiResponse<Order>> fail(
            HttpServletRequest request,
            @PathVariable Long id,
            @RequestBody Map<String, String> body) {
        return ResponseEntity.ok(ApiResponse.ok("Order failed",
                orderService.fail(id, body.get("reason"), currentUserId(request), isAdmin(request))));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> delete(HttpServletRequest request, @PathVariable Long id) {
        assertAdmin(request);
        orderService.delete(id);
        return ResponseEntity.ok(ApiResponse.ok("Order deleted", null));
    }

    // ── helpers ──────────────────────────────────────────────────────────────

    private DispatchRequestDto toDispatchRequest(Order order) {
        List<DispatchRequestDto.ItemRequest> items = order.getItems().stream()
                .map(item -> new DispatchRequestDto.ItemRequest(
                        item.getProductId(), item.getAssignedQuantity()))
                .toList();
        return new DispatchRequestDto(
                order.getId(),
                order.getSourceLocation().getId(),
                order.getDestinationLocation().getId(),
                order.getRequestedDate(),
                order.getRequestedStartTime(),
                order.getRequestedEndTime(),
                items);
    }

    private Long primaryShiftId(DispatchResultDto result) {
        if (result.legs().isEmpty() || result.legs().get(0).trips().isEmpty()) return null;
        return result.legs().get(0).trips().get(0).shiftId();
    }
}
