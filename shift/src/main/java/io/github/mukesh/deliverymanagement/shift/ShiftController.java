package io.github.mukesh.deliverymanagement.shift;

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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/shifts")
public class ShiftController extends AuthenticatedApiController {

    @Autowired
    private ShiftService shiftService;

    @GetMapping
    public ResponseEntity<ApiResponse<List<Shift>>> findAll() {
        return ResponseEntity.ok(ApiResponse.ok(shiftService.findAll()));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<Shift>> findById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(shiftService.findById(id)));
    }

    @GetMapping("/driver/{driverId}")
    public ResponseEntity<ApiResponse<List<Shift>>> findByDriverId(@PathVariable Long driverId) {
        return ResponseEntity.ok(ApiResponse.ok(shiftService.findByDriverId(driverId)));
    }

    /** vehicleId is optional — vehicle can be allocated later via POST /{id}/vehicle */
    @PostMapping
    public ResponseEntity<ApiResponse<Shift>> create(
            @RequestParam Long driverId,
            @RequestParam(required = false) Long vehicleId,
            @RequestBody Shift shift) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.created(shiftService.create(driverId, vehicleId, shift)));
    }

    @PostMapping("/{id}/vehicle")
    public ResponseEntity<ApiResponse<Shift>> allocateVehicle(
            @PathVariable Long id,
            @RequestParam Long vehicleId) {
        return ResponseEntity.ok(ApiResponse.ok("Vehicle allocated", shiftService.allocateVehicle(id, vehicleId)));
    }

    @PostMapping("/{id}/start")
    public ResponseEntity<ApiResponse<Shift>> start(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(shiftService.start(id)));
    }

    @PostMapping("/{id}/complete")
    public ResponseEntity<ApiResponse<Shift>> complete(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(shiftService.complete(id)));
    }

    @PostMapping("/{id}/cancel")
    public ResponseEntity<ApiResponse<Shift>> cancel(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(shiftService.cancel(id)));
    }

    /**
     * POST /api/shifts/populate
     * Auto-populates working-day shifts for a driver for a given month.
     *
     * Body:
     * {
     *   "driverId": 1,
     *   "year": 2024,
     *   "month": 6,
     *   "offDays": ["THURSDAY", "FRIDAY"],   // optional, defaults to THU + FRI
     *   "startTime": "08:00",                // optional, defaults to 08:00
     *   "endTime":   "16:00"                 // optional, defaults to 16:00
     * }
     *
     * Skips days that already have a shift for this driver.
     * Returns all newly created shifts.
     */
    @PostMapping("/populate")
    public ResponseEntity<ApiResponse<List<Shift>>> populate(@RequestBody ShiftPopulateRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.created(shiftService.populateMonthlyShifts(request)));
    }
}
