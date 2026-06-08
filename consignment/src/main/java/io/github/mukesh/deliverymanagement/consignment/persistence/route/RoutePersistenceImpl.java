package io.github.mukesh.deliverymanagement.consignment.persistence.route;

import io.github.mukesh.deliverymanagement.consignment.models.route.Route;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public class RoutePersistenceImpl implements RoutePersistence {

    @Autowired
    private RouteRepository routeRepository;

    @Override
    public Page<Route> findAll(Pageable pageable) {
        return routeRepository.findAll(pageable);
    }

    @Override
    public Optional<Route> findById(Long id) {
        return routeRepository.findByIdWithLocations(id);
    }

    @Override
    public Optional<Route> findBySourceAndDestination(Long sourceId, Long destinationId) {
        Optional<Route> byTerminal = routeRepository.findBySourceIdAndTerminalId(sourceId, destinationId);
        if (byTerminal.isPresent()) return byTerminal;
        return routeRepository.findBySourceIdAndHubId(sourceId, destinationId);
    }

    @Override
    public Route save(Route route) {
        return routeRepository.save(route);
    }

    @Override
    public void delete(Long id) {
        routeRepository.deleteById(id);
    }
}
