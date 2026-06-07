package io.github.mukesh.deliverymanagement.location.persistence;

import io.github.mukesh.deliverymanagement.location.models.Location;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public class LocationPersistenceImpl implements LocationPersistence {

    @Autowired
    private LocationRepository locationRepository;

    @Override
    public Page<Location> findAll(Pageable pageable) {
        return locationRepository.findAll(pageable);
    }

    @Override
    public Optional<Location> findById(Long id) {
        return locationRepository.findById(id);
    }

    @Override
    public Optional<Location> findByName(String name) {
        return locationRepository.findByName(name);
    }

    @Override
    public boolean existsByName(String name) {
        return locationRepository.existsByName(name);
    }

    @Override
    public List<Location> findAllByIds(List<Long> ids) {
        return ids.isEmpty() ? List.of() : locationRepository.findAllById(ids);
    }

    @Override
    public Location save(Location location) {
        return locationRepository.save(location);
    }

    @Override
    public void delete(Long id) {
        locationRepository.deleteById(id);
    }
}
