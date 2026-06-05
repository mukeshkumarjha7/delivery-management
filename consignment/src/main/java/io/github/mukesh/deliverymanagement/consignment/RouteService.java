package io.github.mukesh.deliverymanagement.consignment;

import io.github.mukesh.deliverymanagement.common.exception.ResourceNotFoundException;
import io.github.mukesh.deliverymanagement.common.util.DistanceCalculator;
import io.github.mukesh.deliverymanagement.driver.Driver;
import io.github.mukesh.deliverymanagement.driver.DriverPersistence;
import io.github.mukesh.deliverymanagement.location.Location;
import io.github.mukesh.deliverymanagement.location.LocationService;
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
    private DriverPersistence driverPersistence;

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
        Driver driver = driverPersistence.findById(driverId)
                .orElseThrow(() -> new ResourceNotFoundException("Driver", driverId));
        return driverAssignmentPersistence.save(new DriverAssignment(location, driver));
    }

    private void requireCoordinates(Location loc) {
        if (loc.getLatitude() == null || loc.getLongitude() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Location '" + loc.getName() + "' has no coordinates. Set lat/lon before creating a route.");
        }
    }
}
