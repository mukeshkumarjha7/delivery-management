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
import io.github.mukesh.deliverymanagement.order.dto.OrderDto;
import io.github.mukesh.deliverymanagement.order.models.Order;
import io.github.mukesh.deliverymanagement.order.service.OrderService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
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

    @GetMapping
    public ResponseEntity<?> findAll(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(defaultValue = "0") int pageNumber,
            @RequestParam(defaultValue = "10") int pageSize) {
        if (date != null) {
            List<OrderDto> orders = orderService.findByDate(date).stream()
                    .map(OrderDto::from).toList();
            return ResponseEntity.ok(ApiResponse.ok(orders));
        }
        Page<OrderDto> page = orderService.findAll(
                PageRequest.of(pageNumber, pageSize, Sort.by("id").ascending()))
                .map(OrderDto::from);
        return ResponseEntity.ok(ApiResponse.ok(PagedResponse.of(page)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<OrderDto>> findById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(OrderDto.from(orderService.findById(id))));
    }

    @GetMapping("/driver/{driverId}")
    public ResponseEntity<ApiResponse<List<OrderDto>>> findByDriver(@PathVariable Long driverId) {
        List<OrderDto> orders = orderService.findByDriverId(driverId).stream()
                .map(OrderDto::from).toList();
        return ResponseEntity.ok(ApiResponse.ok(orders));
    }

    @GetMapping("/driver/{driverId}/schedule")
    public ResponseEntity<ApiResponse<List<DriverShiftScheduleDto>>> driverSchedule(@PathVariable Long driverId) {
        return ResponseEntity.ok(ApiResponse.ok(orderService.getDriverSchedule(driverId)));
    }

    @GetMapping("/pending")
    public ResponseEntity<ApiResponse<List<OrderDto>>> pending() {
        List<OrderDto> orders = orderService.findPending().stream()
                .map(OrderDto::from).toList();
        return ResponseEntity.ok(ApiResponse.ok(orders));
    }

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

    @PostMapping("/{id}/load")
    public ResponseEntity<ApiResponse<OrderDto>> load(
            HttpServletRequest request,
            @PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok("Order loaded",
                OrderDto.from(orderService.load(id, currentUserId(request), isAdmin(request)))));
    }

    @GetMapping("/{id}/location")
    public ResponseEntity<ApiResponse<OrderLocationDto>> location(@PathVariable Long id) {
        orderService.findById(id);
        return ResponseEntity.ok(ApiResponse.ok(driverLocationService.getOrderLocation(id)));
    }

    @PostMapping("/{id}/start")
    public ResponseEntity<ApiResponse<OrderDto>> start(
            HttpServletRequest request,
            @PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok("Order started",
                OrderDto.from(orderService.start(id, currentUserId(request), isAdmin(request)))));
    }

    @PostMapping("/{id}/complete")
    public ResponseEntity<ApiResponse<OrderDto>> complete(
            HttpServletRequest request,
            @PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok("Order completed",
                OrderDto.from(orderService.complete(id, currentUserId(request), isAdmin(request)))));
    }

    @PostMapping("/{id}/fail")
    public ResponseEntity<ApiResponse<OrderDto>> fail(
            HttpServletRequest request,
            @PathVariable Long id,
            @RequestBody Map<String, String> body) {
        return ResponseEntity.ok(ApiResponse.ok("Order failed",
                OrderDto.from(orderService.fail(id, body.get("reason"), currentUserId(request), isAdmin(request)))));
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
