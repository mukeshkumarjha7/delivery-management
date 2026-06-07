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
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
public class ShiftService extends BaseService {

    @Autowired
    private ShiftPersistence shiftPersistence;

    @Autowired
    private DriverService driverService;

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
    public Optional<Shift> findByDriverIdAndDate(Long driverId, LocalDate date) {
        return shiftPersistence.findByDriverIdAndDate(driverId, date);
    }

    @Transactional(readOnly = true)
    public List<Shift> findByDriverIdAndMonth(Long driverId, int year, int month) {
        return shiftPersistence.findByDriverIdAndMonth(driverId, year, month);
    }

    /** All non-cancelled shifts on a given calendar date (SCHEDULED + ACTIVE). Used for fleet status. */
    @Transactional(readOnly = true)
    public List<Shift> findByShiftDate(LocalDate date) {
        return shiftPersistence.findByShiftDate(date);
    }

    @Transactional(readOnly = true)
    public List<Shift> findActive() {
        return shiftPersistence.findByStatus(ShiftStatus.ACTIVE);
    }

    /** Returns true when the driver has a shift scheduled on the given date (i.e. it is not an off day). */
    @Transactional(readOnly = true)
    public boolean hasShiftOnDate(Long driverId, LocalDate date) {
        return shiftPersistence.shiftExistsForDriverOnDate(driverId, date);
    }

    /** Batch-fetch shifts by ID — used to pre-load all driver shifts before iterating vehicle loads. */
    @Transactional(readOnly = true)
    public List<Shift> findAllByIds(List<Long> ids) {
        return shiftPersistence.findAllByIds(ids);
    }

    /** Drivers with SCHEDULED shifts that overlap [startTime, endTime) on date, optionally at a specific hub. */
    @Transactional(readOnly = true)
    public List<Shift> findScheduledShiftsMatchingWindow(
            LocalDate date, LocalTime startTime, LocalTime endTime, Long hubLocationId) {
        return shiftPersistence.findScheduledShiftsMatchingWindow(date, startTime, endTime, hubLocationId);
    }

    /** Creates a shift for a driver. Enforces one shift per driver per date. */
    @Transactional
    public Shift create(Long driverId, Shift shift) {
        Driver driver = driverService.findById(driverId);

        if (shiftPersistence.hasActiveShift(driverId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Driver already has an active shift");
        }

        if (shiftPersistence.shiftExistsForDriverOnDate(driverId, shift.getShiftDate())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Driver already has a shift on " + shift.getShiftDate());
        }

        shift.assignDriver(driver);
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
