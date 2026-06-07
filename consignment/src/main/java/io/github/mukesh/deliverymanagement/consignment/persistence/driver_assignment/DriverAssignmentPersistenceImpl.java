package io.github.mukesh.deliverymanagement.consignment.persistence.driver_assignment;

import io.github.mukesh.deliverymanagement.consignment.models.driver_assignment.DriverAssignment;
import io.github.mukesh.deliverymanagement.driver.models.Driver;
import io.github.mukesh.deliverymanagement.shift.models.Shift;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

@Repository
public class DriverAssignmentPersistenceImpl implements DriverAssignmentPersistence {

    @Autowired
    private DriverAssignmentRepository driverAssignmentRepository;

    @Override
    public List<Driver> findDriversByLocationId(Long locationId) {
        return driverAssignmentRepository.findDriversByLocationId(locationId);
    }

    @Override
    public boolean existsByLocationIdAndDriverId(Long locationId, Long driverId) {
        return driverAssignmentRepository.existsByLocationIdAndDriverId(locationId, driverId);
    }

    @Override
    public List<Shift> findAvailableShiftsForLocation(LocalDate date, LocalTime startTime,
                                                      LocalTime endTime, Long locationId) {
        return driverAssignmentRepository.findAvailableShiftsForLocation(date, startTime, endTime, locationId);
    }

    @Override
    public DriverAssignment save(DriverAssignment assignment) {
        return driverAssignmentRepository.save(assignment);
    }
}
