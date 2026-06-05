package io.github.mukesh.deliverymanagement.consignment.persistence.route;

import io.github.mukesh.deliverymanagement.consignment.models.route.Route;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RouteRepository extends JpaRepository<Route, Long> {
}
