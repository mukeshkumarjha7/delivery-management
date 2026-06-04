package io.github.mukesh.deliverymanagement.module.gps;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface GpsLocationRepository extends JpaRepository<GpsLocation, Long> {

    Optional<GpsLocation> findFirstByVehicleIdOrderByRecordedAtDesc(Long vehicleId);
}
