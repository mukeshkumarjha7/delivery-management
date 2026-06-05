package io.github.mukesh.deliverymanagement.driver;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.Optional;

public interface DriverPersistence {

    Page<Driver> findAll(Pageable pageable);

    Optional<Driver> findById(Long id);

    boolean existsByLicenseNumber(String licenseNumber);

    Driver save(Driver driver);
}
