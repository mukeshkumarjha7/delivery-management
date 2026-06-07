package io.github.mukesh.deliverymanagement.driver.persistence;

import io.github.mukesh.deliverymanagement.driver.models.Driver;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public class DriverPersistenceImpl implements DriverPersistence {

    @Autowired
    private DriverRepository driverRepository;

    @Override
    public Page<Driver> findAll(Pageable pageable) {
        return driverRepository.findAll(pageable);
    }

    @Override
    public Optional<Driver> findById(Long id) {
        return driverRepository.findById(id);
    }

    @Override
    public boolean existsByLicenseNumber(String licenseNumber) {
        return driverRepository.existsByLicenseNumber(licenseNumber);
    }

    @Override
    public List<Driver> findAllByIds(List<Long> ids) {
        return ids.isEmpty() ? List.of() : driverRepository.findAllById(ids);
    }

    @Override
    public Driver save(Driver driver) {
        return driverRepository.save(driver);
    }

    @Override
    public void delete(Long id) {
        driverRepository.deleteById(id);
    }
}
