package io.github.mukesh.deliverymanagement.consignment.persistence.trip;

import io.github.mukesh.deliverymanagement.consignment.models.trip.Trip;
import io.github.mukesh.deliverymanagement.driver.models.Driver;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDate;
import java.util.List;

public interface TripRepository extends JpaRepository<Trip, Long> {

    List<Trip> findByRouteId(Long routeId);

    /** Drivers who completed a leg arriving at the given location within a date range. */
    @Query("""
            SELECT DISTINCT t.driver FROM Trip t
            WHERE t.toLocation.id = :locationId
              AND t.tripDate BETWEEN :from AND :to
              AND t.status = io.github.mukesh.deliverymanagement.consignment.TripStatus.COMPLETED
            """)
    List<Driver> findDriversWhoArrivedAt(Long locationId, LocalDate from, LocalDate to);

    /** All trips for a driver within a date range (used for rest-day detection). */
    @Query("""
            SELECT t FROM Trip t
            WHERE t.driver.id = :driverId
              AND t.tripDate BETWEEN :from AND :to
              AND t.status NOT IN (
                io.github.mukesh.deliverymanagement.consignment.TripStatus.CANCELLED
              )
            """)
    List<Trip> findActiveTripsForDriver(Long driverId, LocalDate from, LocalDate to);
}
