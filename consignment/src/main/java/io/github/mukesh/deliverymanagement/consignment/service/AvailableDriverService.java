package io.github.mukesh.deliverymanagement.consignment.service;

import io.github.mukesh.deliverymanagement.common.exception.ResourceNotFoundException;
import io.github.mukesh.deliverymanagement.common.util.DistanceCalculator;
import io.github.mukesh.deliverymanagement.consignment.dto.AvailableDriverDto;
import io.github.mukesh.deliverymanagement.consignment.dto.RouteDto;
import io.github.mukesh.deliverymanagement.consignment.models.route.Route;
import io.github.mukesh.deliverymanagement.consignment.persistence.driver_assignment.DriverAssignmentPersistence;
import io.github.mukesh.deliverymanagement.consignment.persistence.trip.TripPersistence;
import io.github.mukesh.deliverymanagement.driver.models.Driver;
import io.github.mukesh.deliverymanagement.location.models.Location;
import io.github.mukesh.deliverymanagement.location.service.LocationService;
import io.github.mukesh.deliverymanagement.shift.models.Shift;
import io.github.mukesh.deliverymanagement.shift.service.ShiftService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Set;

@Service
public class AvailableDriverService {

    private static final int PAGE_SIZE = 10;

    @Autowired
    private DriverAssignmentPersistence driverAssignmentPersistence;

    @Autowired
    private TripPersistence tripPersistence;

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
     * Finds up to 10 drivers assigned to the source location who are free on the given date/window.
     * Accepts destination as a location ID; distance is computed from stored coordinates.
     */
    @Transactional(readOnly = true)
    public List<AvailableDriverDto> findAvailable(Long sourceLocationId,
                                                  Long destLocationId,
                                                  LocalDate shiftDate,
                                                  LocalTime startTime,
                                                  LocalTime endTime) {
        Location source = locationService.findById(sourceLocationId);
        Location dest   = locationService.findById(destLocationId);
        requireCoordinates(source);
        requireCoordinates(dest);

        double distanceKm = DistanceCalculator.haversineKm(
                source.getLatitude(), source.getLongitude(),
                dest.getLatitude(), dest.getLongitude());
        DistanceCalculator.validateMaxRange(distanceKm);

        return driversForLeg(source, dest, shiftDate, startTime, endTime);
    }

    /**
     * Public entry-point for dispatch planning: returns available drivers for a direct leg
     * from {@code fromId} → {@code toId} on the given date/time window.
     */
    @Transactional(readOnly = true)
    public List<AvailableDriverDto> findDriversForLeg(Long fromId, Long toId,
                                                       LocalDate date,
                                                       LocalTime startTime,
                                                       LocalTime endTime) {
        Location from = locationService.findById(fromId);
        Location to   = locationService.findById(toId);
        return driversForLeg(from, to, date, startTime, endTime);
    }

    // ── helpers ───────────────────────────────────────────────────────────────

    /**
     * Two-tier driver selection for a single route leg (from → to, on date).
     *
     * Tier 1 — ideal (minimises deadhead km): driver hub = to, not busy today,
     *   last trip ended at from.  Resolved with 2 DB queries:
     *   1. findScheduledShiftsMatchingWindow  → SCHEDULED shifts with hub = to
     *   2. findTier1QualifiedDriverIds        → from the candidate IDs, keep those
     *      whose last trip ended at from AND who have no trip today (single combined query).
     *
     * Tier 2 — fallback: SCHEDULED shift for a free driver who is hub-assigned to from
     *   OR explicitly assigned via DriverAssignment.  Resolved with 1 DB query:
     *   3. findAvailableShiftsForLocation     → shifts matching all criteria in one shot.
     */
    private List<AvailableDriverDto> driversForLeg(Location from, Location to,
                                                    LocalDate date,
                                                    LocalTime startTime,
                                                    LocalTime endTime) {
        if (from.getLatitude() == null || to.getLatitude() == null) return List.of();

        double dist = DistanceCalculator.haversineKm(
                from.getLatitude(), from.getLongitude(),
                to.getLatitude(), to.getLongitude());

        // Tier 1 — Query 1: SCHEDULED shifts overlapping the window, driver hub = destination.
        List<Shift> tier1Candidates = shiftService.findScheduledShiftsMatchingWindow(
                date, startTime, endTime, to.getId());

        if (!tier1Candidates.isEmpty()) {
            // Tier 1 — Query 2: from the candidate driver IDs, keep those whose last trip
            // ended at from AND who are not busy today (combined into one DB round-trip).
            List<Long> candidateIds = tier1Candidates.stream()
                    .map(s -> s.getDriver().getId()).toList();
            Set<Long> qualifiedIds = Set.copyOf(
                    tripPersistence.findTier1QualifiedDriverIds(candidateIds, from.getId(), date));

            List<AvailableDriverDto> tier1 = tier1Candidates.stream()
                    .filter(s -> qualifiedIds.contains(s.getDriver().getId()))
                    .limit(PAGE_SIZE)
                    .map(s -> toDto(s, dist))
                    .toList();

            if (!tier1.isEmpty()) return tier1;
        }

        // Tier 2 — Query 3: single query that finds SCHEDULED for driver, free shifts for drivers
        // whose hub = from OR who are explicitly assigned to from via DriverAssignment.
        return driverAssignmentPersistence
                .findAvailableShiftsForLocation(date, startTime, endTime, from.getId())
                .stream()
                .limit(PAGE_SIZE)
                .map(s -> toDto(s, dist))
                .toList();
    }

    private AvailableDriverDto toDto(Shift shift, double distKm) {
        Driver d = shift.getDriver();
        return new AvailableDriverDto(
                d.getId(), d.getName(), d.getPhone(),
                shift.getId(), shift.getShiftDate(),
                shift.getStartTime(), shift.getEndTime(),
                distKm);
    }

    private void requireCoordinates(Location loc) {
        if (loc.getLatitude() == null || loc.getLongitude() == null) {
            throw new ResourceNotFoundException("Coordinates missing for location: " + loc.getName());
        }
    }
}
