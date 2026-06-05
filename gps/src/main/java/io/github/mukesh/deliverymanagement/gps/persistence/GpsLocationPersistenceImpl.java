package io.github.mukesh.deliverymanagement.gps.persistence;

import io.github.mukesh.deliverymanagement.gps.models.GpsLocation;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public class GpsLocationPersistenceImpl implements GpsLocationPersistence {

    @Autowired
    private GpsLocationRepository gpsLocationRepository;

    @Override
    public GpsLocation save(GpsLocation location) {
        return gpsLocationRepository.save(location);
    }

    @Override
    public Optional<GpsLocation> findLatestByVehicleId(Long vehicleId) {
        return gpsLocationRepository.findFirstByVehicleIdOrderByRecordedAtDesc(vehicleId);
    }
}
