package io.github.mukesh.deliverymanagement.gps.persistence;

import io.github.mukesh.deliverymanagement.gps.models.GpsLocation;

import java.util.Optional;

public interface GpsLocationPersistence {

    GpsLocation save(GpsLocation location);

    Optional<GpsLocation> findLatestByVehicleId(Long vehicleId);
}
