package io.github.mukesh.deliverymanagement.inventory.controller;

import io.github.mukesh.deliverymanagement.common.controller.AuthenticatedApiController;
import io.github.mukesh.deliverymanagement.common.response.ApiResponse;
import io.github.mukesh.deliverymanagement.common.response.PagedResponse;
import io.github.mukesh.deliverymanagement.inventory.dto.InventoryBatchCreateDto;
import io.github.mukesh.deliverymanagement.inventory.models.Inventory;
import io.github.mukesh.deliverymanagement.inventory.service.InventoryService;
import io.github.mukesh.deliverymanagement.inventory.dto.InventoryTransactionDto;
import io.github.mukesh.deliverymanagement.inventory.dto.LocationInventorySummaryDto;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.format.annotation.DateTimeFormat;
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

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/inventory")
public class InventoryController extends AuthenticatedApiController {

    @Autowired
    private InventoryService inventoryService;

    @GetMapping
    public ResponseEntity<ApiResponse<PagedResponse<Inventory>>> findAll(
            @RequestParam(defaultValue = "0") int pageNumber,
            @RequestParam(defaultValue = "10") int pageSize) {
        return ResponseEntity.ok(ApiResponse.ok(
                PagedResponse.of(inventoryService.findAll(PageRequest.of(pageNumber, pageSize)))));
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

    /**
     * POST /api/inventory/batch
     *
     * Creates or restocks inventory for multiple products at one location in a single transaction.
     * If an entry already exists for a product at that location, the quantity is added to the
     * existing balance. If no entry exists, a new one is created.
     *
     * Request body:
     * {
     *   "locationId": 1,
     *   "items": [
     *     { "productId": 1, "quantityGallons": 5000.00 },
     *     { "productId": 2, "quantityGallons": 3000.00 }
     *   ]
     * }
     */
    @PostMapping("/batch")
    public ResponseEntity<ApiResponse<List<Inventory>>> batchCreate(
            HttpServletRequest request,
            @RequestBody InventoryBatchCreateDto dto) {
        assertAdmin(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.created(inventoryService.batchCreate(dto)));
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
            @RequestBody Map<String, Object> body) {
        assertAdmin(request);
        BigDecimal amount = new BigDecimal(body.get("amount").toString());
        String note = body.containsKey("note") ? body.get("note").toString() : null;
        return ResponseEntity.ok(ApiResponse.ok(inventoryService.restock(id, amount, note)));
    }

    @PostMapping("/{id}/consume")
    public ResponseEntity<ApiResponse<Inventory>> consume(
            HttpServletRequest request,
            @PathVariable Long id,
            @RequestBody Map<String, Object> body) {
        assertAdmin(request);
        BigDecimal amount = new BigDecimal(body.get("amount").toString());
        String note = body.containsKey("note") ? body.get("note").toString() : null;
        return ResponseEntity.ok(ApiResponse.ok(inventoryService.consume(id, amount, note)));
    }

    @GetMapping("/{id}/transactions")
    public ResponseEntity<ApiResponse<List<InventoryTransactionDto>>> transactions(
            @PathVariable Long id,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return ResponseEntity.ok(ApiResponse.ok(inventoryService.getTransactions(id, date)));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> delete(HttpServletRequest request, @PathVariable Long id) {
        assertAdmin(request);
        inventoryService.delete(id);
        return ResponseEntity.ok(ApiResponse.ok("Inventory deleted", null));
    }
}
