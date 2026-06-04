package io.github.mukesh.deliverymanagement.gps;

import java.util.Optional;

public interface GpsLocationPersistence {

    GpsLocation save(GpsLocation location);

    Optional<GpsLocation> findLatestByVehicleId(Long vehicleId);
}
