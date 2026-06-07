package io.github.mukesh.deliverymanagement.tracking.persistence;

import io.github.mukesh.deliverymanagement.tracking.models.TrackingLocation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface TrackingLocationRepository extends JpaRepository<TrackingLocation, Long> {

    Optional<TrackingLocation> findFirstByVehicleIdOrderByRecordedAtDesc(Long vehicleId);
}
