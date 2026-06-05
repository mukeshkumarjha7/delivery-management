package io.github.mukesh.deliverymanagement.consignment.persistence.driver_assignment;

import io.github.mukesh.deliverymanagement.consignment.models.driver_assignment.DriverAssignment;
import io.github.mukesh.deliverymanagement.driver.models.Driver;

import java.util.List;

public interface DriverAssignmentPersistence {

    List<Driver> findDriversByLocationId(Long locationId);

    boolean existsByLocationIdAndDriverId(Long locationId, Long driverId);

    DriverAssignment save(DriverAssignment assignment);
}
