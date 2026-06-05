package io.github.mukesh.deliverymanagement.consignment;

import io.github.mukesh.deliverymanagement.driver.Driver;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Repository;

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
    public DriverAssignment save(DriverAssignment assignment) {
        return driverAssignmentRepository.save(assignment);
    }
}
