package io.github.mukesh.deliverymanagement.consignment.persistence.driver_assignment;

import io.github.mukesh.deliverymanagement.consignment.models.driver_assignment.DriverAssignment;
import io.github.mukesh.deliverymanagement.driver.models.Driver;
import io.github.mukesh.deliverymanagement.shift.models.Shift;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

public interface DriverAssignmentPersistence {

    List<Driver> findDriversByLocationId(Long locationId);

    boolean existsByLocationIdAndDriverId(Long locationId, Long driverId);

    /**
     * SCHEDULED shifts for free drivers (hub = locationId OR assigned to locationId)
     * that overlap the given time window on date.  Single DB query replacing three
     * separate calls to driver-assignment, driver, and shift services.
     */
    List<Shift> findAvailableShiftsForLocation(LocalDate date, LocalTime startTime,
                                               LocalTime endTime, Long locationId);

    DriverAssignment save(DriverAssignment assignment);
}
