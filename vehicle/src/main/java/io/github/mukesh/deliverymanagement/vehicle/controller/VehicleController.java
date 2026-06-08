package io.github.mukesh.deliverymanagement.vehicle.controller;

import io.github.mukesh.deliverymanagement.common.controller.AuthenticatedApiController;
import io.github.mukesh.deliverymanagement.common.response.ApiResponse;
import io.github.mukesh.deliverymanagement.common.response.PagedResponse;
import io.github.mukesh.deliverymanagement.vehicle.models.Vehicle;
import io.github.mukesh.deliverymanagement.vehicle.service.VehicleService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/vehicles")
public class VehicleController extends AuthenticatedApiController {

    @Autowired
    private VehicleService vehicleService;

    @GetMapping
    public ResponseEntity<ApiResponse<PagedResponse<Vehicle>>> findAll(
            @RequestParam(defaultValue = "0") int pageNumber,
            @RequestParam(defaultValue = "10") int pageSize) {
        return ResponseEntity.ok(ApiResponse.ok(
                PagedResponse.of(vehicleService.findAll(PageRequest.of(pageNumber, pageSize)))));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<Vehicle>> findById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(vehicleService.findById(id)));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<Vehicle>> create(
            HttpServletRequest request,
            @RequestBody Vehicle vehicle) {
        assertAdmin(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.created(vehicleService.create(vehicle)));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<Vehicle>> update(
            HttpServletRequest request,
            @PathVariable Long id,
            @RequestBody Vehicle vehicle) {
        assertAdmin(request);
        return ResponseEntity.ok(ApiResponse.ok("Vehicle updated", vehicleService.update(id, vehicle)));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> delete(HttpServletRequest request, @PathVariable Long id) {
        assertAdmin(request);
        vehicleService.delete(id);
        return ResponseEntity.ok(ApiResponse.ok("Vehicle deleted", null));
    }
}
