package io.github.mukesh.deliverymanagement.consignment.controller;

import io.github.mukesh.deliverymanagement.common.controller.AuthenticatedApiController;
import io.github.mukesh.deliverymanagement.common.response.ApiResponse;
import io.github.mukesh.deliverymanagement.consignment.models.driver_assignment.DriverAssignment;
import io.github.mukesh.deliverymanagement.consignment.service.RouteService;
import io.github.mukesh.deliverymanagement.driver.models.Driver;
import io.github.mukesh.deliverymanagement.consignment.persistence.driver_assignment.DriverAssignmentPersistence;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/driver-assignments")
public class DriverAssignmentController extends AuthenticatedApiController {

    @Autowired private RouteService routeService;
    @Autowired private DriverAssignmentPersistence driverAssignmentPersistence;

    /**
     * POST /api/driver-assignments
     * Body: { "locationId": 1, "driverId": 2 }
     * Assigns a driver to a source or hub location for future dispatch selection.
     */
    @PostMapping
    public ResponseEntity<ApiResponse<DriverAssignment>> assign(
            HttpServletRequest request,
            @RequestBody Map<String, Long> body) {
        assertAdmin(request);
        Long locationId = body.get("locationId");
        Long driverId   = body.get("driverId");
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.created(routeService.assignDriverToLocation(locationId, driverId)));
    }

    /**
     * GET /api/driver-assignments/location/{locationId}
     * Lists all drivers assigned to the given source or hub location.
     */
    @GetMapping("/location/{locationId}")
    public ResponseEntity<ApiResponse<List<Driver>>> findByLocation(@PathVariable Long locationId) {
        return ResponseEntity.ok(ApiResponse.ok(
                driverAssignmentPersistence.findDriversByLocationId(locationId)));
    }
}
