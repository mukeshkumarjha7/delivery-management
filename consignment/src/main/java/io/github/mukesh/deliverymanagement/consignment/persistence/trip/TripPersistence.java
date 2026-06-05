package io.github.mukesh.deliverymanagement.consignment.persistence.trip;

import io.github.mukesh.deliverymanagement.consignment.models.trip.Trip;
import io.github.mukesh.deliverymanagement.driver.models.Driver;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface TripPersistence {

    Trip save(Trip trip);

    Optional<Trip> findById(Long id);

    List<Trip> findByRouteId(Long routeId);

    List<Driver> findDriversWhoArrivedAt(Long locationId, LocalDate from, LocalDate to);

    List<Trip> findActiveTripsForDriver(Long driverId, LocalDate from, LocalDate to);
}
