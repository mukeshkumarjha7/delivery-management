package io.github.mukesh.deliverymanagement.location.persistence;

import io.github.mukesh.deliverymanagement.location.models.Location;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Optional;

public interface LocationPersistence {

    Page<Location> findAll(Pageable pageable);

    Optional<Location> findById(Long id);

    Optional<Location> findByName(String name);

    boolean existsByName(String name);

    List<Location> findAllByIds(List<Long> ids);

    Location save(Location location);

    void delete(Long id);
}
