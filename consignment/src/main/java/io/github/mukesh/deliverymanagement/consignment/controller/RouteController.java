package io.github.mukesh.deliverymanagement.consignment.controller;

import io.github.mukesh.deliverymanagement.common.controller.AuthenticatedApiController;
import io.github.mukesh.deliverymanagement.common.response.ApiResponse;
import io.github.mukesh.deliverymanagement.common.response.PagedResponse;
import io.github.mukesh.deliverymanagement.consignment.dto.RouteDto;
import io.github.mukesh.deliverymanagement.consignment.service.RouteService;
import io.github.mukesh.deliverymanagement.consignment.dto.AvailableDriverDto;
import io.github.mukesh.deliverymanagement.consignment.models.driver_assignment.DriverAssignment;
import io.github.mukesh.deliverymanagement.consignment.service.AvailableDriverService;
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
    public ResponseEntity<ApiResponse<PagedResponse<RouteDto>>> findAll(
            @RequestParam(defaultValue = "0") int pageNumber,
            @RequestParam(defaultValue = "10") int offset) {
        return ResponseEntity.ok(ApiResponse.ok(
                PagedResponse.of(routeService.findAll(PageRequest.of(pageNumber, offset)).map(RouteDto::from))));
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
     * POST /api/routes/location/{locationId}/driver/{driverId}
     * Assigns a driver to a source or hub location.
     */
    @PostMapping("/location/{locationId}/driver/{driverId}")
    public ResponseEntity<ApiResponse<DriverAssignment>> assignDriver(
            HttpServletRequest request,
            @PathVariable Long locationId,
            @PathVariable Long driverId) {
        assertAdmin(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.created(routeService.assignDriverToLocation(locationId, driverId)));
    }

    /**
     * GET /api/routes/{id}/drivers?shiftDate=2024-06-10&startTime=08:00&endTime=16:00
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

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> delete(HttpServletRequest request, @PathVariable Long id) {
        assertAdmin(request);
        routeService.delete(id);
        return ResponseEntity.ok(ApiResponse.ok("Route deleted", null));
    }
}
