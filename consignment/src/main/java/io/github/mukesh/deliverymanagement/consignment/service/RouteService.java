package io.github.mukesh.deliverymanagement.consignment.service;

import io.github.mukesh.deliverymanagement.common.exception.ResourceNotFoundException;
import io.github.mukesh.deliverymanagement.common.util.DistanceCalculator;
import io.github.mukesh.deliverymanagement.consignment.models.driver_assignment.DriverAssignment;
import io.github.mukesh.deliverymanagement.consignment.models.route.Route;
import io.github.mukesh.deliverymanagement.consignment.persistence.driver_assignment.DriverAssignmentPersistence;
import io.github.mukesh.deliverymanagement.consignment.persistence.route.RoutePersistence;
import io.github.mukesh.deliverymanagement.driver.models.Driver;
import io.github.mukesh.deliverymanagement.driver.service.DriverService;
import io.github.mukesh.deliverymanagement.location.models.Location;
import io.github.mukesh.deliverymanagement.location.service.LocationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Service
public class RouteService {

    @Autowired
    private RoutePersistence routePersistence;

    @Autowired
    private DriverAssignmentPersistence driverAssignmentPersistence;

    @Autowired
    private LocationService locationService;

    @Autowired
    private DriverService driverService;

    @Transactional(readOnly = true)
    public Page<Route> findAll(Pageable pageable) {
        return routePersistence.findAll(pageable);
    }

    @Transactional(readOnly = true)
    public Route findById(Long id) {
        return routePersistence.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Route", id));
    }

    @Transactional
    public Route create(String name, Long sourceId, Long hubId, Long terminalId) {
        Location source   = locationService.findById(sourceId);
        Location hub      = locationService.findById(hubId);
        Location terminal = locationService.findById(terminalId);

        requireCoordinates(source);
        requireCoordinates(hub);
        requireCoordinates(terminal);

        double distKm = DistanceCalculator.haversineKm(
                source.getLatitude(), source.getLongitude(),
                terminal.getLatitude(), terminal.getLongitude());

        boolean multiDay = distKm > DistanceCalculator.MAX_DISTANCE_KM;

        return routePersistence.save(new Route(
                name, source, hub, terminal,
                BigDecimal.valueOf(distKm).setScale(2, RoundingMode.HALF_UP),
                multiDay));
    }

    @Transactional
    public DriverAssignment assignDriverToLocation(Long locationId, Long driverId) {
        if (driverAssignmentPersistence.existsByLocationIdAndDriverId(locationId, driverId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Driver is already assigned to this location");
        }
        Location location = locationService.findById(locationId);
        Driver driver = driverService.findById(driverId);
        return driverAssignmentPersistence.save(new DriverAssignment(location, driver));
    }

    @Transactional
    public void delete(Long id) {
        findById(id);
        routePersistence.delete(id);
    }

    private void requireCoordinates(Location loc) {
        if (loc.getLatitude() == null || loc.getLongitude() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Location '" + loc.getName() + "' has no coordinates. Set lat/lon before creating a route.");
        }
    }
}
