package io.github.mukesh.deliverymanagement.driver.controller;

import io.github.mukesh.deliverymanagement.common.controller.AuthenticatedApiController;
import io.github.mukesh.deliverymanagement.common.response.ApiResponse;
import io.github.mukesh.deliverymanagement.common.response.PagedResponse;
import io.github.mukesh.deliverymanagement.driver.models.Driver;
import io.github.mukesh.deliverymanagement.driver.service.DriverService;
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
@RequestMapping("/drivers")
public class DriverController extends AuthenticatedApiController {

    @Autowired
    private DriverService driverService;

    @GetMapping
    public ResponseEntity<ApiResponse<PagedResponse<Driver>>> findAll(
            @RequestParam(defaultValue = "0") int pageNumber,
            @RequestParam(defaultValue = "10") int pageSize) {
        return ResponseEntity.ok(ApiResponse.ok(
                PagedResponse.of(driverService.findAll(PageRequest.of(pageNumber, pageSize)))));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<Driver>> findById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(driverService.findById(id)));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<Driver>> create(
            HttpServletRequest request,
            @RequestParam Long userId,
            @RequestBody Driver driver) {
        assertAdmin(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.created(driverService.create(driver, userId)));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<Driver>> update(
            HttpServletRequest request,
            @PathVariable Long id,
            @RequestBody Driver driver) {
        assertAdmin(request);
        return ResponseEntity.ok(ApiResponse.ok("Driver updated", driverService.update(id, driver)));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> delete(HttpServletRequest request, @PathVariable Long id) {
        assertAdmin(request);
        driverService.delete(id);
        return ResponseEntity.ok(ApiResponse.ok("Driver deleted", null));
    }
}
