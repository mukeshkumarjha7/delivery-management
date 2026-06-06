package io.github.mukesh.deliverymanagement.shift.service;

import io.github.mukesh.deliverymanagement.common.exception.ResourceNotFoundException;
import io.github.mukesh.deliverymanagement.common.service.BaseService;
import io.github.mukesh.deliverymanagement.common.service.ShiftCompletionPolicy;
import io.github.mukesh.deliverymanagement.driver.models.Driver;
import java.time.DayOfWeek;
import io.github.mukesh.deliverymanagement.driver.service.DriverService;
import io.github.mukesh.deliverymanagement.shift.models.Shift;
import io.github.mukesh.deliverymanagement.shift.dto.ShiftPopulateRequest;
import io.github.mukesh.deliverymanagement.shift.models.ShiftStatus;
import io.github.mukesh.deliverymanagement.shift.persistence.ShiftPersistence;
import io.github.mukesh.deliverymanagement.vehicle.models.Vehicle;
import io.github.mukesh.deliverymanagement.vehicle.service.VehicleService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

@Service
public class ShiftService extends BaseService {

    @Autowired
    private ShiftPersistence shiftPersistence;

    @Autowired
    private DriverService driverService;

    @Autowired
    private VehicleService vehicleService;

    @Autowired(required = false)
    private List<ShiftCompletionPolicy> completionPolicies = new ArrayList<>();

    @Transactional(readOnly = true)
    public Page<Shift> findAll(Pageable pageable) {
        return shiftPersistence.findAll(pageable);
    }

    @Transactional(readOnly = true)
    public Shift findById(Long id) {
        return shiftPersistence.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Shift", id));
    }

    @Transactional(readOnly = true)
    public List<Shift> findByDriverId(Long driverId) {
        return shiftPersistence.findByDriverId(driverId);
    }

    @Transactional(readOnly = true)
    public List<Shift> findActive() {
        return shiftPersistence.findByStatus(ShiftStatus.ACTIVE);
    }

    /**
     * Creates a shift for a driver. vehicleId is optional — a vehicle can be
     * allocated later via allocateVehicle(). Enforces one vehicle per date when provided.
     */
    @Transactional
    public Shift create(Long driverId, Long vehicleId, Shift shift) {
        Driver driver = driverService.findById(driverId);

        if (shiftPersistence.hasActiveShift(driverId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Driver already has an active shift");
        }

        shift.assignDriver(driver);

        if (vehicleId != null) {
            Vehicle vehicle = vehicleService.findById(vehicleId);
            if (shiftPersistence.vehicleAlreadyBookedOnDate(vehicleId, shift.getShiftDate())) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "Vehicle " + vehicle.getPlateNumber() + " is already allocated on " + shift.getShiftDate());
            }
            shift.assignVehicle(vehicle);
        }

        return shiftPersistence.save(shift);
    }

    /** Assigns a vehicle to an existing shift (the "vehicle allocation" step). */
    @Transactional
    public Shift allocateVehicle(Long shiftId, Long vehicleId) {
        Shift shift = findById(shiftId);
        if (shift.getStatus() != ShiftStatus.SCHEDULED) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Vehicle can only be allocated to a SCHEDULED shift");
        }
        Vehicle vehicle = vehicleService.findById(vehicleId);
        if (shiftPersistence.vehicleAlreadyBookedOnDate(vehicleId, shift.getShiftDate())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Vehicle " + vehicle.getPlateNumber() + " is already allocated on " + shift.getShiftDate());
        }
        shift.assignVehicle(vehicle);
        return shiftPersistence.save(shift);
    }

    @Transactional
    public Shift start(Long id, Long currentUserId, boolean isAdmin) {
        Shift shift = findById(id);
        assertOwnerOrAdmin(shift.getDriver().getUser().getId(), currentUserId, isAdmin);
        if (shift.getStatus() != ShiftStatus.SCHEDULED) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Only SCHEDULED shifts can be started");
        }
        if (shift.getVehicle() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Cannot start a shift without a vehicle allocated");
        }
        shift.start();
        return shiftPersistence.save(shift);
    }

    @Transactional
    public Shift complete(Long id, Long currentUserId, boolean isAdmin) {
        Shift shift = findById(id);
        assertOwnerOrAdmin(shift.getDriver().getUser().getId(), currentUserId, isAdmin);
        if (shift.getStatus() != ShiftStatus.ACTIVE) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Only ACTIVE shifts can be completed");
        }
        completionPolicies.forEach(p -> p.validate(id));
        shift.complete();
        return shiftPersistence.save(shift);
    }

    /**
     * Auto-populates shifts for a driver for every working day in the given month.
     *
     * Working day = any day NOT in the request's offDays list (default: Thursday + Friday).
     * Days that already have a shift for this driver are silently skipped.
     * No vehicle is assigned — use POST /shifts/{id}/vehicle to allocate one later.
     *
     * Returns all newly created shifts for the month.
     */
    @Transactional
    public List<Shift> populateMonthlyShifts(ShiftPopulateRequest req) {
        List<DayOfWeek> offDays = req.resolvedOffDays();
        if (offDays.size() != 2) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Exactly 2 off days per week are required; got " + offDays.size());
        }
        Driver driver = driverService.findById(req.driverId());

        LocalDate firstDay = LocalDate.of(req.year(), req.month(), 1);
        LocalDate lastDay  = firstDay.withDayOfMonth(firstDay.lengthOfMonth());

        List<Shift> created = new ArrayList<>();
        for (LocalDate date = firstDay; !date.isAfter(lastDay); date = date.plusDays(1)) {
            if (req.resolvedOffDays().contains(date.getDayOfWeek())) continue;
            if (shiftPersistence.shiftExistsForDriverOnDate(driver.getId(), date)) continue;

            LocalTime shiftStart;
            LocalTime shiftEnd;
            if (req.isConstantShift()) {
                shiftStart = req.resolvedStartTime();
                shiftEnd   = req.resolvedEndTime();
            } else {
                // Each 7-day block shifts the window forward by 2 hours:
                // week 0 (days 1-7) → +0h, week 1 (days 8-14) → +2h, etc.
                long weekOffset = ((date.getDayOfMonth() - 1) / 7) * 2L;
                shiftStart = req.resolvedStartTime().plusHours(weekOffset);
                shiftEnd   = req.resolvedEndTime().plusHours(weekOffset);
            }

            Shift shift = new Shift(date, shiftStart, shiftEnd);
            shift.assignDriver(driver);
            created.add(shiftPersistence.save(shift));
        }
        return created;
    }

    @Transactional
    public Shift cancel(Long id, Long currentUserId, boolean isAdmin) {
        Shift shift = findById(id);
        assertOwnerOrAdmin(shift.getDriver().getUser().getId(), currentUserId, isAdmin);
        if (shift.getStatus() == ShiftStatus.COMPLETED || shift.getStatus() == ShiftStatus.CANCELLED) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Cannot cancel a shift that is already COMPLETED or CANCELLED");
        }
        shift.cancel();
        return shiftPersistence.save(shift);
    }

    @Transactional
    public void delete(Long id) {
        findById(id);
        shiftPersistence.delete(id);
    }

}
