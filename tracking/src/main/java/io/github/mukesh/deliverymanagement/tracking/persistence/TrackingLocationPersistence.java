package io.github.mukesh.deliverymanagement.tracking.persistence;

import io.github.mukesh.deliverymanagement.tracking.models.TrackingLocation;

import java.util.Optional;

public interface TrackingLocationPersistence {

    TrackingLocation save(TrackingLocation location);

    Optional<TrackingLocation> findLatestByVehicleId(Long vehicleId);
}
