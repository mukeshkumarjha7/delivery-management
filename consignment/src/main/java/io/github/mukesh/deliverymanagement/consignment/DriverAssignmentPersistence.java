package io.github.mukesh.deliverymanagement.consignment;

import io.github.mukesh.deliverymanagement.driver.Driver;

import java.util.List;

public interface DriverAssignmentPersistence {

    List<Driver> findDriversByLocationId(Long locationId);

    boolean existsByLocationIdAndDriverId(Long locationId, Long driverId);

    DriverAssignment save(DriverAssignment assignment);
}
