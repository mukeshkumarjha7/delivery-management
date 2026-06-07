package io.github.mukesh.deliverymanagement.tracking.controller;

import io.github.mukesh.deliverymanagement.common.controller.AuthenticatedApiController;
import io.github.mukesh.deliverymanagement.common.response.ApiResponse;
import io.github.mukesh.deliverymanagement.tracking.service.TrackingBufferService;
import io.github.mukesh.deliverymanagement.tracking.service.TrackingLocationService;
import io.github.mukesh.deliverymanagement.tracking.dto.TrackingPingDto;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;

@RestController
@RequestMapping("/tracking")
public class TrackingLocationController extends AuthenticatedApiController {

    @Autowired private TrackingBufferService trackingBufferService;
    @Autowired private TrackingLocationService trackingLocationService;

    /**
     * POST /api/tracking/location
     * Writes to Redis only. DB persistence happens via the 5-minute cron job.
     * Body: { "vehicleId": 1, "shiftId": 5, "latitude": 40.7128,
     *         "longitude": -74.0060, "recordedAt": "2024-01-01T10:00:00Z" }
     *
     * vehicleId is required — location is tracked per vehicle.
     * shiftId links the ping to a driver shift for DB persistence.
     * Fleet status (driver location) is at GET /api/fleet/status.
     */
    @PostMapping("/location")
    public ResponseEntity<ApiResponse<Void>> recordLocation(@RequestBody TrackingPingDto ping) {
        if (ping.vehicleId() == null) {
            return ResponseEntity.badRequest()
                    .body(ApiResponse.error("vehicleId is required"));
        }
        if (!trackingLocationService.isShiftActive(ping.shiftId())) {
            return ResponseEntity.status(HttpStatus.ACCEPTED)
                    .body(ApiResponse.ok("No active shift — location not recorded", null));
        }
        TrackingPingDto withTime = ping.recordedAt() != null ? ping
                : new TrackingPingDto(ping.vehicleId(), ping.shiftId(),
                                      ping.latitude(), ping.longitude(), Instant.now());
        trackingBufferService.buffer(withTime);
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(ApiResponse.ok("Location buffered", null));
    }
}
