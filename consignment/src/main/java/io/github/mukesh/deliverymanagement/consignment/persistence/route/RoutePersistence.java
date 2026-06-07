package io.github.mukesh.deliverymanagement.consignment.persistence.route;

import io.github.mukesh.deliverymanagement.consignment.models.route.Route;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.Optional;

public interface RoutePersistence {

    Page<Route> findAll(Pageable pageable);

    Optional<Route> findById(Long id);

    /**
     * Finds a route whose source matches {@code sourceId} and whose destination
     * (terminal or hub) matches {@code destinationId}.
     * Tries source→terminal first; falls back to source→hub (leg 1 of a multi-day route).
     */
    Optional<Route> findBySourceAndDestination(Long sourceId, Long destinationId);

    Route save(Route route);

    void delete(Long id);
}
