package io.github.mukesh.deliverymanagement.location;

import io.github.mukesh.deliverymanagement.common.exception.ResourceNotFoundException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class LocationService {

    @Autowired
    private LocationPersistence locationPersistence;

    @Transactional(readOnly = true)
    public List<Location> findAll() {
        return locationPersistence.findAll();
    }

    @Transactional(readOnly = true)
    public Location findById(Long id) {
        return locationPersistence.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Location", id));
    }

    @Transactional
    public Location create(Location location) {
        if (locationPersistence.existsByName(location.getName())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Location '" + location.getName() + "' already exists");
        }
        return locationPersistence.save(location);
    }

    @Transactional
    public Location update(Long id, Location updated) {
        Location existing = findById(id);
        existing.update(updated.getName(), updated.getAddress(), updated.getLatitude(), updated.getLongitude());
        return locationPersistence.save(existing);
    }
}
