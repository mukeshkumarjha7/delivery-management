package io.github.mukesh.deliverymanagement.tracking.persistence;

import io.github.mukesh.deliverymanagement.tracking.models.TrackingLocation;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public class TrackingLocationPersistenceImpl implements TrackingLocationPersistence {

    @Autowired
    private TrackingLocationRepository trackingLocationRepository;

    @Override
    public TrackingLocation save(TrackingLocation location) {
        return trackingLocationRepository.save(location);
    }

    @Override
    public Optional<TrackingLocation> findLatestByVehicleId(Long vehicleId) {
        return trackingLocationRepository.findFirstByVehicleIdOrderByRecordedAtDesc(vehicleId);
    }
}
