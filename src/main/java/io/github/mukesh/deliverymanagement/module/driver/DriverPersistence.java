package io.github.mukesh.deliverymanagement.module.driver;

import java.util.List;
import java.util.Optional;

public interface DriverPersistence {

    List<Driver> findAll();

    Optional<Driver> findById(Long id);

    boolean existsByLicenseNumber(String licenseNumber);

    Driver save(Driver driver);
}
