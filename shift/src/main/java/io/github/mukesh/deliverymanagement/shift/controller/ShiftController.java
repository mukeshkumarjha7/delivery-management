package io.github.mukesh.deliverymanagement.shift.controller;

import io.github.mukesh.deliverymanagement.common.controller.AuthenticatedApiController;
import io.github.mukesh.deliverymanagement.common.response.ApiResponse;
import io.github.mukesh.deliverymanagement.common.response.PagedResponse;
import io.github.mukesh.deliverymanagement.shift.models.Shift;
import io.github.mukesh.deliverymanagement.shift.dto.ShiftPopulateRequest;
import io.github.mukesh.deliverymanagement.shift.service.ShiftService;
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

@RestController
@RequestMapping("/shifts")
public class ShiftController extends AuthenticatedApiController {

    @Autowired
    private ShiftService shiftService;

    @GetMapping
    public ResponseEntity<ApiResponse<PagedResponse<Shift>>> findAll(
            @RequestParam(defaultValue = "0") int pageNumber,
            @RequestParam(defaultValue = "10") int offset) {
        return ResponseEntity.ok(ApiResponse.ok(
                PagedResponse.of(shiftService.findAll(PageRequest.of(pageNumber, offset)))));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<Shift>> findById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(shiftService.findById(id)));
    }

    @GetMapping("/driver/{driverId}")
    public ResponseEntity<ApiResponse<List<Shift>>> findByDriverId(@PathVariable Long driverId) {
        return ResponseEntity.ok(ApiResponse.ok(shiftService.findByDriverId(driverId)));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<Shift>> create(
            HttpServletRequest request,
            @RequestParam Long driverId,
            @RequestParam(required = false) Long vehicleId,
            @RequestBody Shift shift) {
        assertAdmin(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.created(shiftService.create(driverId, vehicleId, shift)));
    }

    @PostMapping("/{id}/vehicle")
    public ResponseEntity<ApiResponse<Shift>> allocateVehicle(
            HttpServletRequest request,
            @PathVariable Long id,
            @RequestParam Long vehicleId) {
        assertAdmin(request);
        return ResponseEntity.ok(ApiResponse.ok("Vehicle allocated", shiftService.allocateVehicle(id, vehicleId)));
    }

    @PostMapping("/populate")
    public ResponseEntity<ApiResponse<List<Shift>>> populate(
            HttpServletRequest request,
            @RequestBody ShiftPopulateRequest populateRequest) {
        assertAdmin(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.created(shiftService.populateMonthlyShifts(populateRequest)));
    }

    // driver operations — assigned driver or admin only

    @PostMapping("/{id}/start")
    public ResponseEntity<ApiResponse<Shift>> start(
            HttpServletRequest request,
            @PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(shiftService.start(id, currentUserId(request), isAdmin(request))));
    }

    @PostMapping("/{id}/complete")
    public ResponseEntity<ApiResponse<Shift>> complete(
            HttpServletRequest request,
            @PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(shiftService.complete(id, currentUserId(request), isAdmin(request))));
    }

    @PostMapping("/{id}/cancel")
    public ResponseEntity<ApiResponse<Shift>> cancel(
            HttpServletRequest request,
            @PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(shiftService.cancel(id, currentUserId(request), isAdmin(request))));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> delete(HttpServletRequest request, @PathVariable Long id) {
        assertAdmin(request);
        shiftService.delete(id);
        return ResponseEntity.ok(ApiResponse.ok("Shift deleted", null));
    }
}
