package io.github.mukesh.deliverymanagement.consignment.persistence.trip;

import io.github.mukesh.deliverymanagement.consignment.models.trip.Trip;
import io.github.mukesh.deliverymanagement.vehicle.models.Vehicle;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

public interface TripRepository extends JpaRepository<Trip, Long> {

    /** The active (IN_PROGRESS) trip for an order, if any. */
    Optional<Trip> findFirstByOrderIdAndStatus(
            Long orderId,
            io.github.mukesh.deliverymanagement.consignment.models.trip.TripStatus status);

    /** Most recent non-cancelled trip for an order (fallback when no active trip). */
    Optional<Trip> findFirstByOrderIdAndStatusNotOrderByTripDateDescEndTimeDesc(
            Long orderId,
            io.github.mukesh.deliverymanagement.consignment.models.trip.TripStatus status);

    /**
     * From the given set of driver IDs, returns those whose most recent non-cancelled
     * trip before {@code date} ended at {@code fromLocationId} AND who have no
     * non-cancelled trip on {@code date}.  A single query replaces the former separate
     * findBusyDriverIdsOnDate + findLastTripsForDriversBefore calls.
     */
    @Query("""
            SELECT t.driver.id FROM Trip t
            WHERE t.driver.id IN :driverIds
              AND t.tripDate < :date
              AND t.toLocation.id = :fromLocationId
              AND t.status <> io.github.mukesh.deliverymanagement.consignment.models.trip.TripStatus.CANCELLED
              AND NOT EXISTS (
                SELECT 1 FROM Trip t2
                WHERE t2.driver.id = t.driver.id
                  AND t2.tripDate < :date
                  AND t2.status <> io.github.mukesh.deliverymanagement.consignment.models.trip.TripStatus.CANCELLED
                  AND (t2.tripDate > t.tripDate
                       OR (t2.tripDate = t.tripDate AND t2.startTime > t.startTime))
              )
              AND NOT EXISTS (
                SELECT 1 FROM Trip t3
                WHERE t3.driver.id = t.driver.id
                  AND t3.tripDate = :date
                  AND t3.status <> io.github.mukesh.deliverymanagement.consignment.models.trip.TripStatus.CANCELLED
              )
            """)
    List<Long> findTier1QualifiedDriverIds(
            @Param("driverIds") List<Long> driverIds,
            @Param("fromLocationId") Long fromLocationId,
            @Param("date") LocalDate date);

    /**
     * All IN_PROGRESS trips for the given driver IDs on the given date.
     * Returns at most one trip per driver (a driver can only have one active trip at a time).
     */
    @Query("""
            SELECT t FROM Trip t
            WHERE t.driver.id IN :driverIds
              AND t.tripDate = :date
              AND t.status = io.github.mukesh.deliverymanagement.consignment.models.trip.TripStatus.IN_PROGRESS
            """)
    List<Trip> findInProgressTripsForDriversOnDate(
            @Param("driverIds") List<Long> driverIds,
            @Param("date") LocalDate date);

    /**
     * The most recent COMPLETED trip per driver on the given date.
     * Returns one row per driver (ties broken by latest endTime).
     */
    @Query("""
            SELECT t FROM Trip t
            WHERE t.driver.id IN :driverIds
              AND t.tripDate = :date
              AND t.status = io.github.mukesh.deliverymanagement.consignment.models.trip.TripStatus.COMPLETED
              AND NOT EXISTS (
                SELECT 1 FROM Trip t2
                WHERE t2.driver.id = t.driver.id
                  AND t2.tripDate = :date
                  AND t2.status = io.github.mukesh.deliverymanagement.consignment.models.trip.TripStatus.COMPLETED
                  AND t2.endTime > t.endTime
              )
            """)
    List<Trip> findLatestCompletedTripsForDriversOnDate(
            @Param("driverIds") List<Long> driverIds,
            @Param("date") LocalDate date);

    /**
     * The most recent COMPLETED trip (any date) per driver from the given set.
     * Used as fallback resting-location when the driver has no trip today.
     */
    @Query("""
            SELECT t FROM Trip t
            WHERE t.driver.id IN :driverIds
              AND t.status = io.github.mukesh.deliverymanagement.consignment.models.trip.TripStatus.COMPLETED
              AND NOT EXISTS (
                SELECT 1 FROM Trip t2
                WHERE t2.driver.id = t.driver.id
                  AND t2.status = io.github.mukesh.deliverymanagement.consignment.models.trip.TripStatus.COMPLETED
                  AND (t2.tripDate > t.tripDate
                       OR (t2.tripDate = t.tripDate AND t2.endTime > t.endTime))
              )
            """)
    List<Trip> findLastCompletedTripsForDrivers(@Param("driverIds") List<Long> driverIds);

    /**
     * Vehicles physically present at locationId AND free in the given time window on date.
     * "Present" = most recent non-cancelled trip ended at locationId.
     * "Free"    = no overlapping non-cancelled trip on date.
     */
    @Query("""
            SELECT DISTINCT t.vehicle FROM Trip t
            WHERE t.toLocation.id = :locationId
              AND t.status <> io.github.mukesh.deliverymanagement.consignment.models.trip.TripStatus.CANCELLED
              AND t.vehicle IS NOT NULL
              AND NOT EXISTS (
                SELECT 1 FROM Trip t2
                WHERE t2.vehicle.id = t.vehicle.id
                  AND t2.status <> io.github.mukesh.deliverymanagement.consignment.models.trip.TripStatus.CANCELLED
                  AND (t2.tripDate > t.tripDate
                       OR (t2.tripDate = t.tripDate AND t2.startTime > t.startTime))
              )
              AND NOT EXISTS (
                SELECT 1 FROM Trip t3
                WHERE t3.vehicle.id = t.vehicle.id
                  AND t3.tripDate = :date
                  AND t3.startTime < :endTime AND t3.endTime > :startTime
                  AND t3.status <> io.github.mukesh.deliverymanagement.consignment.models.trip.TripStatus.CANCELLED
              )
            """)
    List<Vehicle> findAvailableVehiclesAt(@Param("locationId") Long locationId,
                                          @Param("date") LocalDate date,
                                          @Param("startTime") LocalTime startTime,
                                          @Param("endTime") LocalTime endTime);
}
