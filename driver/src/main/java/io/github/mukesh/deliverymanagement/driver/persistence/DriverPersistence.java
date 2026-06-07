package io.github.mukesh.deliverymanagement.driver.persistence;

import io.github.mukesh.deliverymanagement.driver.models.Driver;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Optional;

public interface DriverPersistence {

    Page<Driver> findAll(Pageable pageable);

    Optional<Driver> findById(Long id);

    boolean existsByLicenseNumber(String licenseNumber);

    List<Driver> findAllByIds(List<Long> ids);

    Driver save(Driver driver);

    void delete(Long id);
}
