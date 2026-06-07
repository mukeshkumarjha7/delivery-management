package io.github.mukesh.deliverymanagement.consignment.persistence.trip;

import io.github.mukesh.deliverymanagement.consignment.models.trip.Trip;
import io.github.mukesh.deliverymanagement.vehicle.models.Vehicle;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

public interface TripPersistence {

    Trip save(Trip trip);

    /**
     * Driver IDs from the given set whose last non-cancelled trip before {@code date}
     * ended at {@code fromLocationId} AND who have no non-cancelled trip on {@code date}.
     * Combines the former findBusyDriverIdsOnDate + findLastTripsForDriversBefore into
     * a single DB round-trip.
     */
    List<Long> findTier1QualifiedDriverIds(List<Long> driverIds, Long fromLocationId, LocalDate date);

    /** All IN_PROGRESS trips for the given driver IDs on a date (≤1 per driver). */
    List<Trip> findInProgressTripsForDriversOnDate(List<Long> driverIds, LocalDate date);

    /** Most recent COMPLETED trip per driver on the given date (one per driver). */
    List<Trip> findLatestCompletedTripsForDriversOnDate(List<Long> driverIds, LocalDate date);

    /** Most recent COMPLETED trip (any date) per driver — fallback resting location. */
    List<Trip> findLastCompletedTripsForDrivers(List<Long> driverIds);

    /** Vehicles physically present at locationId AND free during [startTime, endTime) on date. */
    List<Vehicle> findAvailableVehiclesAt(Long locationId, LocalDate date, LocalTime startTime, LocalTime endTime);

    /** The active (IN_PROGRESS) trip for an order, if any. */
    Optional<Trip> findCurrentTripForOrder(Long orderId);

    /** Most recent non-cancelled trip for an order. */
    Optional<Trip> findLastTripForOrder(Long orderId);
}
