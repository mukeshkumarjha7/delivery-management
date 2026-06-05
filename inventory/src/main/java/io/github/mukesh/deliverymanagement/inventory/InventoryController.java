package io.github.mukesh.deliverymanagement.inventory;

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

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/inventory")
public class InventoryController extends AuthenticatedApiController {

    @Autowired
    private InventoryService inventoryService;

    @GetMapping
    public ResponseEntity<ApiResponse<List<Inventory>>> findAll() {
        return ResponseEntity.ok(ApiResponse.ok(inventoryService.findAll()));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<Inventory>> findById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(inventoryService.findById(id)));
    }

    @GetMapping("/location/{locationId}")
    public ResponseEntity<ApiResponse<List<Inventory>>> findByLocation(@PathVariable Long locationId) {
        return ResponseEntity.ok(ApiResponse.ok(inventoryService.findByLocationId(locationId)));
    }

    @GetMapping("/summary")
    public ResponseEntity<ApiResponse<List<LocationInventorySummaryDto>>> summary() {
        return ResponseEntity.ok(ApiResponse.ok(inventoryService.getSummary()));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<Inventory>> create(
            HttpServletRequest request,
            @RequestParam Long locationId,
            @RequestParam Long productId,
            @RequestBody Map<String, BigDecimal> body) {
        assertAdmin(request);
        BigDecimal quantity = body.getOrDefault("quantityGallons", BigDecimal.ZERO);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.created(inventoryService.create(locationId, productId, quantity)));
    }

    @PostMapping("/{id}/restock")
    public ResponseEntity<ApiResponse<Inventory>> restock(
            HttpServletRequest request,
            @PathVariable Long id,
            @RequestBody Map<String, BigDecimal> body) {
        assertAdmin(request);
        return ResponseEntity.ok(ApiResponse.ok(inventoryService.restock(id, body.get("amount"))));
    }

    // driver operation — all authenticated

    @PostMapping("/{id}/consume")
    public ResponseEntity<ApiResponse<Inventory>> consume(
            @PathVariable Long id,
            @RequestBody Map<String, BigDecimal> body) {
        return ResponseEntity.ok(ApiResponse.ok(inventoryService.consume(id, body.get("amount"))));
    }
}
