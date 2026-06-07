package io.github.mukesh.deliverymanagement.location.service;

import io.github.mukesh.deliverymanagement.common.exception.ResourceNotFoundException;
import io.github.mukesh.deliverymanagement.location.models.Location;
import io.github.mukesh.deliverymanagement.location.persistence.LocationPersistence;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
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
    public Page<Location> findAll(Pageable pageable) {
        return locationPersistence.findAll(pageable);
    }

    @Transactional(readOnly = true)
    public Location findById(Long id) {
        return locationPersistence.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Location", id));
    }

    /** Batch-fetch locations by ID — used to pre-load hub locations for fleet status. */
    @Transactional(readOnly = true)
    public List<Location> findAllByIds(List<Long> ids) {
        return locationPersistence.findAllByIds(ids);
    }

    @Transactional(readOnly = true)
    public Location findByName(String name) {
        return locationPersistence.findByName(name)
                .orElseThrow(() -> new ResourceNotFoundException("Location '" + name + "'"));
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

    @Transactional
    public void delete(Long id) {
        findById(id);
        locationPersistence.delete(id);
    }
}
