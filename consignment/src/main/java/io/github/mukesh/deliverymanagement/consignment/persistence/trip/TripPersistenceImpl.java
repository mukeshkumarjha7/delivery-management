package io.github.mukesh.deliverymanagement.consignment.persistence.trip;

import io.github.mukesh.deliverymanagement.consignment.models.trip.Trip;
import io.github.mukesh.deliverymanagement.consignment.models.trip.TripStatus;
import io.github.mukesh.deliverymanagement.vehicle.models.Vehicle;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.time.LocalTime;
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
    public List<Long> findTier1QualifiedDriverIds(List<Long> driverIds, Long fromLocationId, LocalDate date) {
        if (driverIds.isEmpty()) return List.of();
        return tripRepository.findTier1QualifiedDriverIds(driverIds, fromLocationId, date);
    }

    @Override
    public List<Trip> findInProgressTripsForDriversOnDate(List<Long> driverIds, LocalDate date) {
        if (driverIds.isEmpty()) return List.of();
        return tripRepository.findInProgressTripsForDriversOnDate(driverIds, date);
    }

    @Override
    public List<Trip> findLatestCompletedTripsForDriversOnDate(List<Long> driverIds, LocalDate date) {
        if (driverIds.isEmpty()) return List.of();
        return tripRepository.findLatestCompletedTripsForDriversOnDate(driverIds, date);
    }

    @Override
    public List<Trip> findLastCompletedTripsForDrivers(List<Long> driverIds) {
        if (driverIds.isEmpty()) return List.of();
        return tripRepository.findLastCompletedTripsForDrivers(driverIds);
    }

    @Override
    public List<Vehicle> findAvailableVehiclesAt(Long locationId, LocalDate date, LocalTime startTime, LocalTime endTime) {
        return tripRepository.findAvailableVehiclesAt(locationId, date, startTime, endTime);
    }

    @Override
    public Optional<Trip> findCurrentTripForOrder(Long orderId) {
        return tripRepository.findFirstByOrderIdAndStatus(orderId, TripStatus.IN_PROGRESS);
    }

    @Override
    public Optional<Trip> findLastTripForOrder(Long orderId) {
        return tripRepository.findFirstByOrderIdAndStatusNotOrderByTripDateDescEndTimeDesc(
                orderId, TripStatus.CANCELLED);
    }
}
