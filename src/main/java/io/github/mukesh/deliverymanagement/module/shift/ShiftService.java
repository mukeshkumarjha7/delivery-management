package io.github.mukesh.deliverymanagement.module.shift;

import io.github.mukesh.deliverymanagement.common.exception.ResourceNotFoundException;
import io.github.mukesh.deliverymanagement.module.driver.Driver;
import io.github.mukesh.deliverymanagement.module.driver.DriverPersistence;
import io.github.mukesh.deliverymanagement.module.vehicle.Vehicle;
import io.github.mukesh.deliverymanagement.module.vehicle.VehiclePersistence;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class ShiftService {

    @Autowired
    private ShiftPersistence shiftPersistence;

    @Autowired
    private DriverPersistence driverPersistence;

    @Autowired
    private VehiclePersistence vehiclePersistence;

    @Transactional(readOnly = true)
    public List<Shift> findAll() {
        return shiftPersistence.findAll();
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

    @Transactional
    public Shift create(Long driverId, Long vehicleId, Shift shift) {
        Driver driver = driverPersistence.findById(driverId)
                .orElseThrow(() -> new ResourceNotFoundException("Driver", driverId));
        Vehicle vehicle = vehiclePersistence.findById(vehicleId)
                .orElseThrow(() -> new ResourceNotFoundException("Vehicle", vehicleId));

        if (shiftPersistence.hasActiveShift(driverId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Driver already has an active shift");
        }
        if (shiftPersistence.vehicleAlreadyBookedOnDate(vehicleId, shift.getShiftDate())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Vehicle " + vehicle.getPlateNumber() + " is already allocated on " + shift.getShiftDate());
        }

        shift.assignTo(driver, vehicle);
        return shiftPersistence.save(shift);
    }

    @Transactional
    public Shift start(Long id) {
        Shift shift = findById(id);
        if (shift.getStatus() != ShiftStatus.SCHEDULED) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Only SCHEDULED shifts can be started");
        }
        shift.start();
        return shiftPersistence.save(shift);
    }

    @Transactional
    public Shift complete(Long id) {
        Shift shift = findById(id);
        if (shift.getStatus() != ShiftStatus.ACTIVE) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Only ACTIVE shifts can be completed");
        }
        shift.complete();
        return shiftPersistence.save(shift);
    }

    @Transactional
    public Shift cancel(Long id) {
        Shift shift = findById(id);
        if (shift.getStatus() == ShiftStatus.COMPLETED || shift.getStatus() == ShiftStatus.CANCELLED) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Cannot cancel a shift that is already COMPLETED or CANCELLED");
        }
        shift.cancel();
        return shiftPersistence.save(shift);
    }
}
