package io.github.mukesh.deliverymanagement.consignment.persistence.route;

import io.github.mukesh.deliverymanagement.consignment.models.route.Route;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface RouteRepository extends JpaRepository<Route, Long> {

    /** Full route: source → terminal (single-day or multi-day via hub). */
    Optional<Route> findBySourceIdAndTerminalId(Long sourceId, Long terminalId);

    /** Partial route: destination is the intermediate hub (execute leg 1 only). */
    Optional<Route> findBySourceIdAndHubId(Long sourceId, Long hubId);
}
