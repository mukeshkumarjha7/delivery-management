package io.github.mukesh.deliverymanagement.module.driver;

import io.github.mukesh.deliverymanagement.common.exception.ResourceNotFoundException;
import io.github.mukesh.deliverymanagement.module.user.User;
import io.github.mukesh.deliverymanagement.module.user.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class DriverService {

    @Autowired
    private DriverPersistence driverPersistence;

    @Autowired
    private UserService userService;

    @Transactional(readOnly = true)
    public List<Driver> findAll() {
        return driverPersistence.findAll();
    }

    @Transactional(readOnly = true)
    public Driver findById(Long id) {
        return driverPersistence.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Driver", id));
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
        existing.update(updated.getName(), updated.getPhone(), updated.getStatus());
        return driverPersistence.save(existing);
    }
}
