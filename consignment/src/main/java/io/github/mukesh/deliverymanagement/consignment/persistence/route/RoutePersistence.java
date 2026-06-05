package io.github.mukesh.deliverymanagement.consignment.persistence.route;

import io.github.mukesh.deliverymanagement.consignment.models.route.Route;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.Optional;

public interface RoutePersistence {

    Page<Route> findAll(Pageable pageable);

    Optional<Route> findById(Long id);

    Route save(Route route);

    void delete(Long id);
}
