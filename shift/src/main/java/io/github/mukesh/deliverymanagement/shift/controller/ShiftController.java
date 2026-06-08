package io.github.mukesh.deliverymanagement.shift.controller;

import io.github.mukesh.deliverymanagement.common.controller.AuthenticatedApiController;
import io.github.mukesh.deliverymanagement.common.response.ApiResponse;
import io.github.mukesh.deliverymanagement.common.response.PagedResponse;
import io.github.mukesh.deliverymanagement.shift.models.Shift;
import io.github.mukesh.deliverymanagement.shift.dto.ShiftPopulateRequest;
import io.github.mukesh.deliverymanagement.shift.service.ShiftService;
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
import java.util.List;

@RestController
@RequestMapping("/shifts")
public class ShiftController extends AuthenticatedApiController {

    @Autowired
    private ShiftService shiftService;

    @GetMapping
    public ResponseEntity<ApiResponse<PagedResponse<Shift>>> findAll(
            @RequestParam(defaultValue = "0") int pageNumber,
            @RequestParam(defaultValue = "10") int pageSize) {
        return ResponseEntity.ok(ApiResponse.ok(
                PagedResponse.of(shiftService.findAll(PageRequest.of(pageNumber, pageSize)))));
    }

    /** GET /api/shifts/date?date=2026-06-07 — all non-cancelled shifts for a calendar date. */
    @GetMapping("/date")
    public ResponseEntity<ApiResponse<List<Shift>>> findByDate(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return ResponseEntity.ok(ApiResponse.ok(shiftService.findByShiftDate(date)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<Shift>> findById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(shiftService.findById(id)));
    }

    /**
     * GET /api/shifts/driver/{driverId}              — all shifts for driver (career history)
     * GET /api/shifts/driver/{driverId}?date=...     — shift on a specific date
     * GET /api/shifts/driver/{driverId}?year=&month= — all shifts in a calendar month
     */
    @GetMapping("/driver/{driverId}")
    public ResponseEntity<?> findByDriverId(
            @PathVariable Long driverId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(required = false) Integer year,
            @RequestParam(required = false) Integer month) {
        if (date != null) {
            return ResponseEntity.ok(ApiResponse.ok(
                    shiftService.findByDriverIdAndDate(driverId, date).orElse(null)));
        }
        if (year != null && month != null) {
            return ResponseEntity.ok(ApiResponse.ok(
                    shiftService.findByDriverIdAndMonth(driverId, year, month)));
        }
        return ResponseEntity.ok(ApiResponse.ok(shiftService.findByDriverId(driverId)));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<Shift>> create(
            HttpServletRequest request,
            @RequestParam Long driverId,
            @RequestBody Shift shift) {
        assertAdmin(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.created(shiftService.create(driverId, shift)));
    }

    @PostMapping("/populate")
    public ResponseEntity<ApiResponse<List<Shift>>> populate(
            HttpServletRequest request,
            @RequestBody ShiftPopulateRequest populateRequest) {
        assertAdmin(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.created(shiftService.populateMonthlyShifts(populateRequest)));
    }

    @PostMapping("/{id}/start")
    public ResponseEntity<ApiResponse<Shift>> start(
            HttpServletRequest request,
            @PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(shiftService.start(id, currentUserId(request), isAdmin(request))));
    }

    @PostMapping("/{id}/complete")
    public ResponseEntity<ApiResponse<Shift>> complete(
            HttpServletRequest request,
            @PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(shiftService.complete(id, currentUserId(request), isAdmin(request))));
    }

    @PostMapping("/{id}/cancel")
    public ResponseEntity<ApiResponse<Shift>> cancel(
            HttpServletRequest request,
            @PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(shiftService.cancel(id, currentUserId(request), isAdmin(request))));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> delete(HttpServletRequest request, @PathVariable Long id) {
        assertAdmin(request);
        shiftService.delete(id);
        return ResponseEntity.ok(ApiResponse.ok("Shift deleted", null));
    }
}
