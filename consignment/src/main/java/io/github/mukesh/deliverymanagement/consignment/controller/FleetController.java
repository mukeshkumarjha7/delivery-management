package io.github.mukesh.deliverymanagement.consignment.controller;

import io.github.mukesh.deliverymanagement.common.controller.AuthenticatedApiController;
import io.github.mukesh.deliverymanagement.common.response.ApiResponse;
import io.github.mukesh.deliverymanagement.consignment.dto.DriverLocationDto;
import io.github.mukesh.deliverymanagement.consignment.service.DriverLocationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/fleet")
public class FleetController extends AuthenticatedApiController {

    @Autowired
    private DriverLocationService driverLocationService;

    /**
     * GET /api/fleet/status?date=2026-06-07
     * GET /api/fleet/status?date=2026-06-07&driverId=42
     *
     * Returns the location of every driver with a non-cancelled shift on the given date.
     * date defaults to today. Omit driverId to get the full fleet.
     *
     * source = "GPS"       → IN_PROGRESS trip with live vehicle GPS.
     * source = "IN_TRANSIT"→ IN_PROGRESS trip but no GPS; shows departure location.
     * source = "DELIVERED" → trip COMPLETED today; shows arrival location.
     * source = "LAST_TRIP" → no trip today; shows last completed trip's destination.
     * source = "HUB"       → no trip history; shows driver's hub location.
     * source = "UNKNOWN"   → no position can be determined.
     */
    @GetMapping("/status")
    public ResponseEntity<ApiResponse<List<DriverLocationDto>>> fleetStatus(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(required = false) Long driverId) {
        LocalDate effectiveDate = date != null ? date : LocalDate.now();
        return ResponseEntity.ok(ApiResponse.ok(driverLocationService.getFleetStatus(effectiveDate, driverId)));
    }
}
