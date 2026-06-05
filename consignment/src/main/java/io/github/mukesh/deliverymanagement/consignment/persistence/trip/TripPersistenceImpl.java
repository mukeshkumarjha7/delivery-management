package io.github.mukesh.deliverymanagement.consignment.persistence.trip;

import io.github.mukesh.deliverymanagement.consignment.models.trip.Trip;
import io.github.mukesh.deliverymanagement.driver.models.Driver;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public class TripPersistenceImpl implements TripPersistence {

    @Autowired
    private TripRepository tripRepository;

    @Override
    public Trip save(Trip trip) {
        return tripRepository.save(trip);
    }

    @Override
    public Optional<Trip> findById(Long id) {
        return tripRepository.findById(id);
    }

    @Override
    public List<Trip> findByRouteId(Long routeId) {
        return tripRepository.findByRouteId(routeId);
    }

    @Override
    public List<Driver> findDriversWhoArrivedAt(Long locationId, LocalDate from, LocalDate to) {
        return tripRepository.findDriversWhoArrivedAt(locationId, from, to);
    }

    @Override
    public List<Trip> findActiveTripsForDriver(Long driverId, LocalDate from, LocalDate to) {
        return tripRepository.findActiveTripsForDriver(driverId, from, to);
    }
}
