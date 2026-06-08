package io.github.mukesh.deliverymanagement.consignment.persistence.route;

import io.github.mukesh.deliverymanagement.consignment.models.route.Route;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface RouteRepository extends JpaRepository<Route, Long> {

    @Query(value = "SELECT DISTINCT r FROM Route r JOIN FETCH r.source JOIN FETCH r.hub JOIN FETCH r.terminal",
           countQuery = "SELECT COUNT(r) FROM Route r")
    Page<Route> findAll(Pageable pageable);

    @Query("SELECT r FROM Route r JOIN FETCH r.source JOIN FETCH r.hub JOIN FETCH r.terminal WHERE r.id = :id")
    Optional<Route> findByIdWithLocations(@Param("id") Long id);

    /** Full route: source → terminal (single-day or multi-day via hub). */
    Optional<Route> findBySourceIdAndTerminalId(Long sourceId, Long terminalId);

    /** Partial route: destination is the intermediate hub (execute leg 1 only). */
    Optional<Route> findBySourceIdAndHubId(Long sourceId, Long hubId);
}
