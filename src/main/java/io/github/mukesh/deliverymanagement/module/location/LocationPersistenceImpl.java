package io.github.mukesh.deliverymanagement.module.location;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public class LocationPersistenceImpl implements LocationPersistence {

    @Autowired
    private LocationRepository locationRepository;

    @Override
    public List<Location> findAll() {
        return locationRepository.findAll();
    }

    @Override
    public Optional<Location> findById(Long id) {
        return locationRepository.findById(id);
    }

    @Override
    public boolean existsByName(String name) {
        return locationRepository.existsByName(name);
    }

    @Override
    public Location save(Location location) {
        return locationRepository.save(location);
    }
}
