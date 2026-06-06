package io.github.mukesh.deliverymanagement.order.controller;

import io.github.mukesh.deliverymanagement.common.controller.AuthenticatedApiController;
import io.github.mukesh.deliverymanagement.common.response.ApiResponse;
import io.github.mukesh.deliverymanagement.common.response.PagedResponse;
import io.github.mukesh.deliverymanagement.order.dto.DriverShiftScheduleDto;
import io.github.mukesh.deliverymanagement.order.models.Order;
import io.github.mukesh.deliverymanagement.order.service.OrderService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/orders")
public class OrderController extends AuthenticatedApiController {

    @Autowired
    private OrderService orderService;

    @GetMapping
    public ResponseEntity<ApiResponse<PagedResponse<Order>>> findAll(
            @RequestParam(defaultValue = "0") int pageNumber,
            @RequestParam(defaultValue = "10") int offset) {
        return ResponseEntity.ok(ApiResponse.ok(
                PagedResponse.of(orderService.findAll(PageRequest.of(pageNumber, offset)))));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<Order>> findById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(orderService.findById(id)));
    }

    @GetMapping("/shift/{shiftId}")
    public ResponseEntity<ApiResponse<List<Order>>> findByShift(@PathVariable Long shiftId) {
        return ResponseEntity.ok(ApiResponse.ok(orderService.findByShiftId(shiftId)));
    }

    @GetMapping("/driver/{driverId}")
    public ResponseEntity<ApiResponse<List<Order>>> findByDriver(@PathVariable Long driverId) {
        return ResponseEntity.ok(ApiResponse.ok(orderService.findByDriverId(driverId)));
    }

    @GetMapping("/driver/{driverId}/schedule")
    public ResponseEntity<ApiResponse<List<DriverShiftScheduleDto>>> driverSchedule(@PathVariable Long driverId) {
        return ResponseEntity.ok(ApiResponse.ok(orderService.getDriverSchedule(driverId)));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<Order>> create(
            HttpServletRequest request,
            @RequestParam Long shiftId,
            @RequestParam Long sourceLocationId,
            @RequestParam Long locationId,
            @RequestBody Order order) {
        assertAdmin(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.created(orderService.create(shiftId, sourceLocationId, locationId, order)));
    }

    // driver operations — all authenticated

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
}
