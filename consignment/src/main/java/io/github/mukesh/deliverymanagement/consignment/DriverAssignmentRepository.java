package io.github.mukesh.deliverymanagement.consignment;

import io.github.mukesh.deliverymanagement.driver.Driver;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface DriverAssignmentRepository extends JpaRepository<DriverAssignment, Long> {

    @Query("SELECT da.driver FROM DriverAssignment da WHERE da.location.id = :locationId")
    List<Driver> findDriversByLocationId(Long locationId);

    boolean existsByLocationIdAndDriverId(Long locationId, Long driverId);
}
