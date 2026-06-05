package io.github.mukesh.deliverymanagement.allocation;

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

@RestController
@RequestMapping("/allocations")
public class AllocationController extends AuthenticatedApiController {

    @Autowired
    private AllocationService allocationService;

    @GetMapping
    public ResponseEntity<ApiResponse<List<Allocation>>> findAll() {
        return ResponseEntity.ok(ApiResponse.ok(allocationService.findAll()));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<Allocation>> findById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(allocationService.findById(id)));
    }

    @GetMapping("/shift/{shiftId}")
    public ResponseEntity<ApiResponse<List<Allocation>>> findByShiftId(@PathVariable Long shiftId) {
        return ResponseEntity.ok(ApiResponse.ok(allocationService.findByShiftId(shiftId)));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<Allocation>> create(HttpServletRequest request,
                                                        @RequestParam Long shiftId,
                                                        @RequestParam Long inventoryId,
                                                        @RequestBody Allocation allocation) {
        assertAdmin(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.created(allocationService.create(shiftId, inventoryId, allocation)));
    }

    // driver operations — all authenticated
    @PostMapping("/{id}/load")
    public ResponseEntity<ApiResponse<Allocation>> markLoaded(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok("Allocation marked as loaded", allocationService.markLoaded(id)));
    }

    @PostMapping("/{id}/return")
    public ResponseEntity<ApiResponse<Allocation>> returnAllocation(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok("Allocation returned to inventory", allocationService.returnAllocation(id)));
    }
}
