package io.github.mukesh.deliverymanagement.driver.service;

import io.github.mukesh.deliverymanagement.common.exception.ResourceNotFoundException;
import io.github.mukesh.deliverymanagement.driver.models.Driver;
import io.github.mukesh.deliverymanagement.driver.persistence.DriverPersistence;
import io.github.mukesh.deliverymanagement.user.models.User;
import io.github.mukesh.deliverymanagement.user.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class DriverService {

    @Autowired
    private DriverPersistence driverPersistence;

    @Autowired
    private UserService userService;

    @Transactional(readOnly = true)
    public Page<Driver> findAll(Pageable pageable) {
        return driverPersistence.findAll(pageable);
    }

    @Transactional(readOnly = true)
    public Driver findById(Long id) {
        return driverPersistence.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Driver", id));
    }

    @Transactional(readOnly = true)
    public List<Driver> findAllByIds(List<Long> ids) {
        return driverPersistence.findAllByIds(ids);
    }

    @Transactional
    public Driver create(Driver driver, Long userId) {
        if (driverPersistence.existsByLicenseNumber(driver.getLicenseNumber())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Driver with license number " + driver.getLicenseNumber() + " already exists");
        }
        User user = userService.findById(userId);
        driver.assignUser(user);
        return driverPersistence.save(driver);
    }

    @Transactional
    public Driver update(Long id, Driver updated) {
        Driver existing = findById(id);
        String newLicense = updated.getLicenseNumber();
        if (!newLicense.equals(existing.getLicenseNumber())) {
            if (driverPersistence.existsByLicenseNumber(newLicense)) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "Driver with license number " + newLicense + " already exists");
            }
            existing.updateLicense(newLicense);
        }
        existing.update(updated.getName(), updated.getPhone(), updated.getStatus());
        return driverPersistence.save(existing);
    }

    @Transactional
    public void delete(Long id) {
        findById(id);
        driverPersistence.delete(id);
    }
}
