package io.github.mukesh.deliverymanagement.gps.controller;

import io.github.mukesh.deliverymanagement.common.controller.AuthenticatedApiController;
import io.github.mukesh.deliverymanagement.common.response.ApiResponse;
import io.github.mukesh.deliverymanagement.gps.dto.FleetStatusDto;
import io.github.mukesh.deliverymanagement.gps.service.GpsBufferService;
import io.github.mukesh.deliverymanagement.gps.service.GpsLocationService;
import io.github.mukesh.deliverymanagement.gps.dto.GpsPingDto;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.List;

@RestController
@RequestMapping("/gps")
public class GpsLocationController extends AuthenticatedApiController {

    @Autowired
    private GpsBufferService gpsBufferService;

    @Autowired
    private GpsLocationService gpsLocationService;

    /**
     * POST /api/gps/location
     * Writes to Redis only. DB persistence happens via the 5-minute cron job.
     * Body: { "vehicleId": 1, "shiftId": 5, "latitude": 40.7128,
     *         "longitude": -74.0060, "recordedAt": "2024-01-01T10:00:00Z" }
     */
    @PostMapping("/location")
    public ResponseEntity<ApiResponse<Void>> recordLocation(@RequestBody GpsPingDto ping) {
        if (!gpsLocationService.isShiftActive(ping.shiftId())) {
            return ResponseEntity.status(HttpStatus.ACCEPTED)
                    .body(ApiResponse.ok("No active shift — location not recorded", null));
        }
        GpsPingDto withTime = ping.recordedAt() != null ? ping
                : new GpsPingDto(ping.vehicleId(), ping.shiftId(),
                                 ping.latitude(), ping.longitude(), Instant.now());
        gpsBufferService.buffer(withTime);
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(ApiResponse.ok("Location buffered", null));
    }

    /**
     * GET /api/gps/fleet/status
     * Reads current positions from Redis — no DB hit.
     * Returns latest known location for every vehicle with an active shift.
     */
    @GetMapping("/fleet/status")
    public ResponseEntity<ApiResponse<List<FleetStatusDto>>> fleetStatus() {
        return ResponseEntity.ok(ApiResponse.ok(gpsLocationService.getFleetStatus()));
    }
}
