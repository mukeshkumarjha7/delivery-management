package io.github.mukesh.deliverymanagement.order;

import io.github.mukesh.deliverymanagement.common.controller.AuthenticatedApiController;
import io.github.mukesh.deliverymanagement.common.response.ApiResponse;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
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
    public ResponseEntity<ApiResponse<List<Order>>> findAll() {
        return ResponseEntity.ok(ApiResponse.ok(orderService.findAll()));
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

    @PostMapping
    public ResponseEntity<ApiResponse<Order>> create(
            HttpServletRequest request,
            @RequestParam Long shiftId,
            @RequestParam Long locationId,
            @RequestBody Order order) {
        assertAdmin(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.created(orderService.create(shiftId, locationId, order)));
    }

    // driver operations — all authenticated

    @PostMapping("/{id}/complete")
    public ResponseEntity<ApiResponse<Order>> complete(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok("Order completed", orderService.complete(id)));
    }

    @PostMapping("/{id}/fail")
    public ResponseEntity<ApiResponse<Order>> fail(
            @PathVariable Long id,
            @RequestBody Map<String, String> body) {
        return ResponseEntity.ok(ApiResponse.ok("Order failed",
                orderService.fail(id, body.get("reason"))));
    }
}
