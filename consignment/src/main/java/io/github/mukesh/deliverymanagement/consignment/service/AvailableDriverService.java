package io.github.mukesh.deliverymanagement.consignment.service;

import io.github.mukesh.deliverymanagement.common.exception.ResourceNotFoundException;
import io.github.mukesh.deliverymanagement.common.util.DistanceCalculator;
import io.github.mukesh.deliverymanagement.consignment.persistence.driver_assignment.DriverAssignmentPersistence;
import io.github.mukesh.deliverymanagement.consignment.models.route.Route;
import io.github.mukesh.deliverymanagement.consignment.dto.RouteDto;
import io.github.mukesh.deliverymanagement.consignment.dto.AvailableDriverDto;
import io.github.mukesh.deliverymanagement.driver.models.Driver;
import io.github.mukesh.deliverymanagement.location.models.Location;
import io.github.mukesh.deliverymanagement.location.service.LocationService;
import io.github.mukesh.deliverymanagement.shift.models.Shift;
import io.github.mukesh.deliverymanagement.shift.service.ShiftService;
import io.github.mukesh.deliverymanagement.shift.models.ShiftStatus;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

@Service
public class AvailableDriverService {

    private static final int PAGE_SIZE = 10;

    @Autowired
    private DriverAssignmentPersistence driverAssignmentPersistence;

    @Autowired
    private ShiftService shiftService;

    @Autowired
    private LocationService locationService;

    @Autowired
    private RouteService routeService;

    /**
     * Returns the route with per-day legs and available drivers.
     *
     * Single-day (≤500km): legs = [{ day:1, Source→Terminal, drivers:[...] }]
     * Multi-day  (>500km): legs = [{ day:1, Source→Hub, drivers:[...] },
     *                               { day:2, Hub→Terminal, drivers:[...] }]
     *
     * Day 2 date = startDate + 1.
     */
    @Transactional(readOnly = true)
    public RouteDto findForRoute(Long routeId,
                                 LocalDate startDate,
                                 LocalTime startTime,
                                 LocalTime endTime) {
        Route route = routeService.findById(routeId);

        if (!route.isMultiDay()) {
            double dist = DistanceCalculator.haversineKm(
                    route.getSource().getLatitude(), route.getSource().getLongitude(),
                    route.getTerminal().getLatitude(), route.getTerminal().getLongitude());

            List<AvailableDriverDto> drivers = driversForLeg(
                    route.getSource(), route.getTerminal(), startDate, startTime, endTime);

            return RouteDto.from(route, List.of(new RouteDto.LegDto(
                    1, startDate,
                    route.getSource().getId(), route.getSource().getName(),
                    route.getTerminal().getId(), route.getTerminal().getName(),
                    dist, drivers)));
        }

        // Day 1: Source → Hub
        double dist1 = DistanceCalculator.haversineKm(
                route.getSource().getLatitude(), route.getSource().getLongitude(),
                route.getHub().getLatitude(), route.getHub().getLongitude());
        List<AvailableDriverDto> day1Drivers = driversForLeg(
                route.getSource(), route.getHub(), startDate, startTime, endTime);

        // Day 2: Hub → Terminal
        double dist2 = DistanceCalculator.haversineKm(
                route.getHub().getLatitude(), route.getHub().getLongitude(),
                route.getTerminal().getLatitude(), route.getTerminal().getLongitude());
        LocalDate day2 = startDate.plusDays(1);
        List<AvailableDriverDto> day2Drivers = driversForLeg(
                route.getHub(), route.getTerminal(), day2, startTime, endTime);

        return RouteDto.from(route, List.of(
                new RouteDto.LegDto(1, startDate,
                        route.getSource().getId(), route.getSource().getName(),
                        route.getHub().getId(), route.getHub().getName(),
                        dist1, day1Drivers),
                new RouteDto.LegDto(2, day2,
                        route.getHub().getId(), route.getHub().getName(),
                        route.getTerminal().getId(), route.getTerminal().getName(),
                        dist2, day2Drivers)));
    }

    /**
     * Finds up to 10 drivers assigned to the source location who are free
     * on the given date/window and whose source→destination leg is ≤500km.
     */
    @Transactional(readOnly = true)
    public List<AvailableDriverDto> findAvailable(Long sourceLocationId,
                                                  LocalDate shiftDate,
                                                  LocalTime startTime,
                                                  LocalTime endTime,
                                                  BigDecimal destLat,
                                                  BigDecimal destLon) {
        Location source = locationService.findById(sourceLocationId);
        if (source.getLatitude() == null || source.getLongitude() == null) {
            throw new ResourceNotFoundException("Coordinates missing for location: " + source.getName());
        }

        double distanceKm = DistanceCalculator.haversineKm(
                source.getLatitude(), source.getLongitude(), destLat, destLon);
        DistanceCalculator.validateMaxRange(distanceKm);

        return driverAssignmentPersistence.findDriversByLocationId(sourceLocationId)
                .stream()
                .filter(d -> isAvailable(d.getId(), shiftDate, startTime, endTime))
                .limit(PAGE_SIZE)
                .map(d -> toDto(d, shiftDate, startTime, endTime, distanceKm))
                .toList();
    }

    // ── helpers ───────────────────────────────────────────────────────────────

    private List<AvailableDriverDto> driversForLeg(Location from, Location to,
                                                    LocalDate date,
                                                    LocalTime startTime,
                                                    LocalTime endTime) {
        if (from.getLatitude() == null || to.getLatitude() == null) return List.of();
        double dist = DistanceCalculator.haversineKm(
                from.getLatitude(), from.getLongitude(),
                to.getLatitude(), to.getLongitude());
        return driverAssignmentPersistence.findDriversByLocationId(from.getId())
                .stream()
                .filter(d -> isAvailable(d.getId(), date, startTime, endTime))
                .limit(PAGE_SIZE)
                .map(d -> toDto(d, date, startTime, endTime, dist))
                .toList();
    }

    private boolean isAvailable(Long driverId, LocalDate date, LocalTime from, LocalTime to) {
        return shiftService.findByDriverId(driverId).stream()
                .filter(s -> s.overlapsWith(date, from, to))
                .noneMatch(s -> s.getStatus() == ShiftStatus.ACTIVE
                        || (s.getStatus() == ShiftStatus.SCHEDULED && s.getVehicle() != null));
    }

    private AvailableDriverDto toDto(Driver d, LocalDate date, LocalTime from, LocalTime to, double distKm) {
        Optional<Shift> freeShift = shiftService.findByDriverId(d.getId()).stream()
                .filter(s -> s.overlapsWith(date, from, to))
                .filter(s -> s.getStatus() == ShiftStatus.SCHEDULED && s.getVehicle() == null)
                .findFirst();
        return new AvailableDriverDto(
                d.getId(), d.getName(), d.getPhone(),
                freeShift.map(Shift::getId).orElse(null),
                freeShift.map(Shift::getShiftDate).orElse(null),
                freeShift.map(Shift::getStartTime).orElse(null),
                freeShift.map(Shift::getEndTime).orElse(null),
                distKm);
    }
}
