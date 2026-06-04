package io.github.mukesh.deliverymanagement.module.location;

import java.util.List;
import java.util.Optional;

public interface LocationPersistence {

    List<Location> findAll();

    Optional<Location> findById(Long id);

    boolean existsByName(String name);

    Location save(Location location);
}
