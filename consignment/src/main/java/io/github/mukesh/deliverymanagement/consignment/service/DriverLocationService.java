package io.github.mukesh.deliverymanagement.consignment.service;

import io.github.mukesh.deliverymanagement.consignment.dto.DriverLocationDto;
import io.github.mukesh.deliverymanagement.consignment.dto.OrderLocationDto;
import io.github.mukesh.deliverymanagement.consignment.models.trip.Trip;
import io.github.mukesh.deliverymanagement.consignment.persistence.trip.TripPersistence;
import io.github.mukesh.deliverymanagement.driver.models.Driver;
import io.github.mukesh.deliverymanagement.tracking.dto.TrackingPingDto;
import io.github.mukesh.deliverymanagement.tracking.service.TrackingBufferService;
import io.github.mukesh.deliverymanagement.location.models.Location;
import io.github.mukesh.deliverymanagement.location.service.LocationService;
import io.github.mukesh.deliverymanagement.shift.models.Shift;
import io.github.mukesh.deliverymanagement.shift.service.ShiftService;
import io.github.mukesh.deliverymanagement.vehicle.models.Vehicle;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class DriverLocationService {

    @Autowired private ShiftService shiftService;
    @Autowired private TripPersistence tripPersistence;
    @Autowired private TrackingBufferService trackingBufferService;
    @Autowired private LocationService locationService;

    /**
     * Returns the location of every driver who has a non-cancelled shift on the given date.
     * Pass {@code driverId} to narrow to a single driver.
     *
     * Resolution order per driver:
     *   1. IN_PROGRESS trip + vehicle GPS    → live GPS coordinates
     *   2. IN_PROGRESS trip, no GPS          → trip's from-location (just departed)
     *   3. COMPLETED trip on the date        → trip's to-location (arrived at destination)
     *   4. No trip today, has any past trip  → last completed trip's to-location
     *   5. No trip history                   → driver's hub location
     *
     * All trip data is pre-fetched in 3 batch queries to avoid N+1 DB hits per driver.
     */
    @Transactional(readOnly = true)
    public List<DriverLocationDto> getFleetStatus(LocalDate date, Long driverId) {
        List<Shift> shifts = shiftService.findByShiftDate(date).stream()
                .filter(s -> driverId == null || s.getDriver().getId().equals(driverId))
                .toList();

        if (shifts.isEmpty()) return List.of();

        List<Long> driverIds = shifts.stream().map(s -> s.getDriver().getId()).toList();

        // 3 batch queries replace the former O(3N) per-driver round-trips.
        Map<Long, Trip> inProgressByDriver = tripPersistence
                .findInProgressTripsForDriversOnDate(driverIds, date).stream()
                .collect(Collectors.toMap(t -> t.getDriver().getId(), t -> t, (a, b) -> a));
        Map<Long, Trip> completedTodayByDriver = tripPersistence
                .findLatestCompletedTripsForDriversOnDate(driverIds, date).stream()
                .collect(Collectors.toMap(t -> t.getDriver().getId(), t -> t, (a, b) -> a));
        Map<Long, Trip> lastTripByDriver = tripPersistence
                .findLastCompletedTripsForDrivers(driverIds).stream()
                .collect(Collectors.toMap(t -> t.getDriver().getId(), t -> t, (a, b) -> a));

        // Batch-fetch hub locations for all drivers (used only in the fallback branch).
        Set<Long> hubLocationIds = shifts.stream()
                .map(s -> s.getDriver().getHubLocationId())
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        Map<Long, Location> hubLocationsById = hubLocationIds.isEmpty()
                ? Map.of()
                : locationService.findAllByIds(List.copyOf(hubLocationIds)).stream()
                        .collect(Collectors.toMap(Location::getId, l -> l));

        return shifts.stream()
                .map(s -> resolveLocation(s, date,
                        inProgressByDriver, completedTodayByDriver,
                        lastTripByDriver, hubLocationsById))
                .toList();
    }

    /**
     * Returns the current location of an order by looking up its trip.
     *
     * source = "GPS"        — order has an active IN_PROGRESS trip with live GPS data.
     * source = "IN_TRANSIT" — order trip exists but no GPS data; shows the from-location.
     * source = "DELIVERED"  — order trip is COMPLETED; shows the destination.
     * source = "UNKNOWN"    — no trip found for this order.
     */
    @Transactional(readOnly = true)
    public OrderLocationDto getOrderLocation(Long orderId) {
        Optional<Trip> activeTrip = tripPersistence.findCurrentTripForOrder(orderId);
        if (activeTrip.isPresent()) {
            Trip trip = activeTrip.get();
            Vehicle vehicle = trip.getVehicle();
            if (vehicle != null) {
                Optional<TrackingPingDto> ping = trackingBufferService.getCurrentPosition(vehicle.getId());
                if (ping.isPresent()) {
                    TrackingPingDto gps = ping.get();
                    return new OrderLocationDto(
                            orderId, trip.getId(),
                            trip.getDriver().getId(), trip.getDriver().getName(),
                            "GPS", gps.latitude(), gps.longitude(),
                            vehicle.getPlateNumber(), null, gps.recordedAt());
                }
            }
            // Trip is active but no GPS signal — return fromLocation as best estimate
            Location from = trip.getFromLocation();
            return new OrderLocationDto(
                    orderId, trip.getId(),
                    trip.getDriver().getId(), trip.getDriver().getName(),
                    "IN_TRANSIT", from.getLatitude(), from.getLongitude(),
                    vehicle != null ? vehicle.getPlateNumber() : null,
                    from.getName(), null);
        }

        Optional<Trip> lastTrip = tripPersistence.findLastTripForOrder(orderId);
        if (lastTrip.isPresent()) {
            Trip trip = lastTrip.get();
            Location dest = trip.getToLocation();
            Vehicle vehicle = trip.getVehicle();
            return new OrderLocationDto(
                    orderId, trip.getId(),
                    trip.getDriver().getId(), trip.getDriver().getName(),
                    "DELIVERED", dest.getLatitude(), dest.getLongitude(),
                    vehicle != null ? vehicle.getPlateNumber() : null,
                    dest.getName(), null);
        }

        return new OrderLocationDto(orderId, null, null, null, "UNKNOWN",
                null, null, null, null, null);
    }

    // ── private helpers ──────────────────────────────────────────────────────

    private DriverLocationDto resolveLocation(
            Shift shift, LocalDate date,
            Map<Long, Trip> inProgressByDriver,
            Map<Long, Trip> completedTodayByDriver,
            Map<Long, Trip> lastTripByDriver,
            Map<Long, Location> hubLocationsById) {

        Driver driver = shift.getDriver();
        Long   driverId = driver.getId();

        // Step 1: IN_PROGRESS trip on this date — driver is currently on the road.
        Trip activeTrip = inProgressByDriver.get(driverId);
        if (activeTrip != null) {
            Vehicle vehicle = activeTrip.getVehicle();
            if (vehicle != null) {
                Optional<TrackingPingDto> ping = trackingBufferService.getCurrentPosition(vehicle.getId());
                if (ping.isPresent()) {
                    TrackingPingDto gps = ping.get();
                    return new DriverLocationDto(
                            driverId, driver.getName(), shift.getId(), "GPS",
                            gps.latitude(), gps.longitude(),
                            vehicle.getId(), vehicle.getPlateNumber(),
                            activeTrip.getId(), activeTrip.getOrderId(), null, gps.recordedAt());
                }
            }
            Location from = activeTrip.getFromLocation();
            return new DriverLocationDto(
                    driverId, driver.getName(), shift.getId(), "IN_TRANSIT",
                    from.getLatitude(), from.getLongitude(),
                    vehicle != null ? vehicle.getId() : null,
                    vehicle != null ? vehicle.getPlateNumber() : null,
                    activeTrip.getId(), activeTrip.getOrderId(), from.getName(), null);
        }

        // Step 2: COMPLETED trip on this date — driver arrived at destination today.
        Trip completedToday = completedTodayByDriver.get(driverId);
        if (completedToday != null) {
            Location dest = completedToday.getToLocation();
            Vehicle vehicle = completedToday.getVehicle();
            return new DriverLocationDto(
                    driverId, driver.getName(), shift.getId(), "DELIVERED",
                    dest.getLatitude(), dest.getLongitude(),
                    vehicle != null ? vehicle.getId() : null,
                    vehicle != null ? vehicle.getPlateNumber() : null,
                    completedToday.getId(), completedToday.getOrderId(), dest.getName(), null);
        }

        // Step 3: No trip today — use last completed trip destination as resting location.
        Trip lastTrip = lastTripByDriver.get(driverId);
        if (lastTrip != null) {
            Location dest = lastTrip.getToLocation();
            Vehicle vehicle = lastTrip.getVehicle();
            return new DriverLocationDto(
                    driverId, driver.getName(), shift.getId(), "LAST_TRIP",
                    dest.getLatitude(), dest.getLongitude(),
                    vehicle != null ? vehicle.getId() : null,
                    vehicle != null ? vehicle.getPlateNumber() : null,
                    lastTrip.getId(), lastTrip.getOrderId(), dest.getName(), null);
        }

        // Step 4: No trip history — fall back to driver's hub location.
        if (driver.getHubLocationId() != null) {
            Location hub = hubLocationsById.get(driver.getHubLocationId());
            if (hub != null) {
                return new DriverLocationDto(
                        driverId, driver.getName(), shift.getId(), "HUB",
                        hub.getLatitude(), hub.getLongitude(),
                        null, null, null, null, hub.getName(), null);
            }
        }

        return new DriverLocationDto(
                driverId, driver.getName(), shift.getId(),
                "UNKNOWN", null, null, null, null, null, null, null, null);
    }
}
