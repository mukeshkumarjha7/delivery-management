package io.github.mukesh.deliverymanagement.location;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.Optional;

public interface LocationPersistence {

    Page<Location> findAll(Pageable pageable);

    Optional<Location> findById(Long id);

    boolean existsByName(String name);

    Location save(Location location);
}
