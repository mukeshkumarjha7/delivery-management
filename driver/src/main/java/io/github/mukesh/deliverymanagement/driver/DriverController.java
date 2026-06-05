package io.github.mukesh.deliverymanagement.driver;

import io.github.mukesh.deliverymanagement.common.controller.AuthenticatedApiController;
import io.github.mukesh.deliverymanagement.common.response.ApiResponse;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/drivers")
public class DriverController extends AuthenticatedApiController {

    @Autowired
    private DriverService driverService;

    @GetMapping
    public ResponseEntity<ApiResponse<List<Driver>>> findAll() {
        return ResponseEntity.ok(ApiResponse.ok(driverService.findAll()));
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
}
