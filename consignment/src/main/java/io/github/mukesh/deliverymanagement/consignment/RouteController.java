package io.github.mukesh.deliverymanagement.consignment;

import io.github.mukesh.deliverymanagement.common.controller.AuthenticatedApiController;
import io.github.mukesh.deliverymanagement.common.response.ApiResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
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

    @GetMapping
    public ResponseEntity<ApiResponse<List<RouteDto>>> findAll() {
        return ResponseEntity.ok(ApiResponse.ok(
                routeService.findAll().stream().map(RouteDto::from).toList()));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<RouteDto>> findById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(RouteDto.from(routeService.findById(id))));
    }

    /**
     * POST /api/routes
     * Body: { "name": "Mumbai–Delhi", "sourceId": 1, "hubId": 2, "terminalId": 3 }
     *
     * Computes Source→Terminal distance; sets multiDay=true if >500km.
     * All three locations must have latitude/longitude stored.
     */
    @PostMapping
    public ResponseEntity<ApiResponse<Route>> create(@RequestBody Map<String, Object> body) {
        String name       = (String) body.get("name");
        Long sourceId     = Long.valueOf(body.get("sourceId").toString());
        Long hubId        = Long.valueOf(body.get("hubId").toString());
        Long terminalId   = Long.valueOf(body.get("terminalId").toString());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.created(routeService.create(name, sourceId, hubId, terminalId)));
    }

    /**
     * POST /api/routes/location/{locationId}/driver/{driverId}
     * Assigns a driver to a source or hub location so they appear in availability searches.
     */
    @PostMapping("/location/{locationId}/driver/{driverId}")
    public ResponseEntity<ApiResponse<DriverAssignment>> assignDriver(
            @PathVariable Long locationId,
            @PathVariable Long driverId) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.created(routeService.assignDriverToLocation(locationId, driverId)));
    }

    /**
     * GET /api/routes/{id}/drivers?shiftDate=2024-06-10&startTime=08:00&endTime=16:00
     *
     * Returns a list of route legs, each with the drivers available for that day.
     *
     * Single-day route (≤500km):
     *   [ { day:1, from:Source, to:Terminal, availableDrivers:[...] } ]
     *
     * Multi-day route (>500km):
     *   [ { day:1, from:Source, to:Hub,      availableDrivers:[...] },
     *     { day:2, from:Hub,    to:Terminal,  availableDrivers:[...] } ]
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
     * GET /api/routes/drivers/available
     * Ad-hoc search: find available drivers at a given source location for a leg.
     * ?sourceLocationId=1&shiftDate=2024-06-10&startTime=08:00&endTime=16:00&destLat=28.6&destLon=77.2
     */
    @GetMapping("/drivers/available")
    public ResponseEntity<ApiResponse<List<AvailableDriverDto>>> availableDrivers(
            @RequestParam Long sourceLocationId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate shiftDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.TIME) LocalTime startTime,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.TIME) LocalTime endTime,
            @RequestParam BigDecimal destLat,
            @RequestParam BigDecimal destLon) {
        return ResponseEntity.ok(ApiResponse.ok(
                availableDriverService.findAvailable(
                        sourceLocationId, shiftDate, startTime, endTime, destLat, destLon)));
    }
}
