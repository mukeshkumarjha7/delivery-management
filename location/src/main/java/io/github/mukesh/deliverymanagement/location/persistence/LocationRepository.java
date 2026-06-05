package io.github.mukesh.deliverymanagement.location.persistence;

import io.github.mukesh.deliverymanagement.location.models.Location;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LocationRepository extends JpaRepository<Location, Long> {

    boolean existsByName(String name);
}
