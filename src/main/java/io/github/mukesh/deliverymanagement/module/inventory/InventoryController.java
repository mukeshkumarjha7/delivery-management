package io.github.mukesh.deliverymanagement.module.inventory;

import io.github.mukesh.deliverymanagement.common.controller.AuthenticatedApiController;
import io.github.mukesh.deliverymanagement.common.response.ApiResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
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

    @GetMapping("/location/{locationName}")
    public ResponseEntity<ApiResponse<List<Inventory>>> findByLocationName(@PathVariable String locationName) {
        return ResponseEntity.ok(ApiResponse.ok(inventoryService.findByLocationName(locationName)));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<Inventory>> create(@RequestBody Inventory inventory) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.created(inventoryService.create(inventory)));
    }

    @PostMapping("/{id}/restock")
    public ResponseEntity<ApiResponse<Inventory>> restock(
            @PathVariable Long id,
            @RequestBody Map<String, BigDecimal> body) {
        BigDecimal amount = body.get("amount");
        return ResponseEntity.ok(ApiResponse.ok(inventoryService.restock(id, amount)));
    }

    @PostMapping("/{id}/consume")
    public ResponseEntity<ApiResponse<Inventory>> consume(
            @PathVariable Long id,
            @RequestBody Map<String, BigDecimal> body) {
        BigDecimal amount = body.get("amount");
        return ResponseEntity.ok(ApiResponse.ok(inventoryService.consume(id, amount)));
    }
}
