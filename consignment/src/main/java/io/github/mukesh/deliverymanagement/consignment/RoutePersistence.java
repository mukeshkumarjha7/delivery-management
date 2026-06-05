package io.github.mukesh.deliverymanagement.consignment;

import java.util.List;
import java.util.Optional;

public interface RoutePersistence {

    List<Route> findAll();

    Optional<Route> findById(Long id);

    Route save(Route route);
}
