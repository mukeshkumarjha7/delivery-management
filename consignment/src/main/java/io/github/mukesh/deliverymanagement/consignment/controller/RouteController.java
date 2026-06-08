package io.github.mukesh.deliverymanagement.consignment.controller;

import io.github.mukesh.deliverymanagement.common.controller.AuthenticatedApiController;
import io.github.mukesh.deliverymanagement.common.response.ApiResponse;
import io.github.mukesh.deliverymanagement.common.response.PagedResponse;
import io.github.mukesh.deliverymanagement.consignment.dto.RouteDto;
import io.github.mukesh.deliverymanagement.consignment.service.RouteService;
import io.github.mukesh.deliverymanagement.consignment.dto.AvailableDriverDto;
import io.github.mukesh.deliverymanagement.consignment.service.AvailableDriverService;
import io.github.mukesh.deliverymanagement.consignment.service.VehicleAvailabilityService;
import io.github.mukesh.deliverymanagement.vehicle.models.Vehicle;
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

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/routes")
public class RouteController extends AuthenticatedApiController {

    @Autowired
    private RouteService routeService;

    @Autowired
    private AvailableDriverService availableDriverService;

    @Autowired
    private VehicleAvailabilityService vehicleAvailabilityService;

    @GetMapping
    public ResponseEntity<ApiResponse<PagedResponse<RouteDto>>> findAll(
            @RequestParam(defaultValue = "0") int pageNumber,
            @RequestParam(defaultValue = "10") int pageSize) {
        return ResponseEntity.ok(ApiResponse.ok(
                PagedResponse.of(routeService.findAll(PageRequest.of(pageNumber, pageSize)).map(RouteDto::from))));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<RouteDto>> findById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(RouteDto.from(routeService.findById(id))));
    }

    /**
     * POST /api/routes
     * Body: { "name": "Mumbai–Delhi", "sourceId": 1, "hubId": 2, "terminalId": 3 }
     */
    @PostMapping
    public ResponseEntity<ApiResponse<RouteDto>> create(
            HttpServletRequest request,
            @RequestBody Map<String, Object> body) {
        assertAdmin(request);
        String name     = (String) body.get("name");
        Long sourceId   = Long.valueOf(body.get("sourceId").toString());
        Long hubId      = Long.valueOf(body.get("hubId").toString());
        Long terminalId = Long.valueOf(body.get("terminalId").toString());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.created(RouteDto.from(routeService.create(name, sourceId, hubId, terminalId))));
    }

    /**
     * GET /api/routes/{id}/drivers?shiftDate=2024-06-10&startTime=08:00&endTime=16:00
     * Returns available drivers per leg for the given route.
     */
    @GetMapping("/{id}/drivers")
    public ResponseEntity<ApiResponse<RouteDto>> availableDriversForRoute(
            @PathVariable Long id,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate shiftDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.TIME) LocalTime startTime,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.TIME) LocalTime endTime) {
        return ResponseEntity.ok(ApiResponse.ok(
                availableDriverService.findForRoute(id, shiftDate, startTime, endTime)));
    }

    /**
     * GET /api/routes/drivers/available?sourceLocationId=1&destinationLocationId=3&shiftDate=...&startTime=...&endTime=...
     * Returns available drivers for a direct leg from source to destination.
     * Uses the same two-tier selection logic as GET /api/routes/{id}/drivers.
     */
    @GetMapping("/drivers/available")
    public ResponseEntity<ApiResponse<List<AvailableDriverDto>>> availableDrivers(
            @RequestParam Long sourceLocationId,
            @RequestParam Long destinationLocationId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate shiftDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.TIME) LocalTime startTime,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.TIME) LocalTime endTime) {
        return ResponseEntity.ok(ApiResponse.ok(
                availableDriverService.findAvailable(
                        sourceLocationId, destinationLocationId, shiftDate, startTime, endTime)));
    }

    /**
     * GET /api/routes/{id}/vehicles/available?date=2024-06-10&startTime=08:00&endTime=16:00
     *
     * Returns vehicles available for a specific route's source location.
     * For multi-day routes, leg=1 uses the route's source; leg=2 uses the hub.
     * Defaults to leg 1 (source) when the leg param is omitted.
     */
    @GetMapping("/{id}/vehicles/available")
    public ResponseEntity<ApiResponse<List<Vehicle>>> availableVehiclesForRoute(
            @PathVariable Long id,
            @RequestParam(defaultValue = "1") int leg,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.TIME) LocalTime startTime,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.TIME) LocalTime endTime) {
        var route = routeService.findById(id);
        var legSource = (leg == 2 && route.isMultiDay()) ? route.getHub() : route.getSource();
        return ResponseEntity.ok(ApiResponse.ok(
                vehicleAvailabilityService.findAvailable(legSource.getId(), date, startTime, endTime)));
    }

    /**
     * GET /api/routes/vehicles/available
     * Returns vehicles physically present at sourceLocationId (last trip ended there)
     * and free during the requested time window (no overlapping trip on that date).
     */
    @GetMapping("/vehicles/available")
    public ResponseEntity<ApiResponse<List<Vehicle>>> availableVehicles(
            @RequestParam Long sourceLocationId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.TIME) LocalTime startTime,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.TIME) LocalTime endTime) {
        return ResponseEntity.ok(ApiResponse.ok(
                vehicleAvailabilityService.findAvailable(sourceLocationId, date, startTime, endTime)));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> delete(HttpServletRequest request, @PathVariable Long id) {
        assertAdmin(request);
        routeService.delete(id);
        return ResponseEntity.ok(ApiResponse.ok("Route deleted", null));
    }
}
