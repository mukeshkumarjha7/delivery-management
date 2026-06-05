package io.github.mukesh.deliverymanagement.driver.persistence;

import io.github.mukesh.deliverymanagement.driver.models.Driver;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DriverRepository extends JpaRepository<Driver, Long> {

    boolean existsByLicenseNumber(String licenseNumber);
}
