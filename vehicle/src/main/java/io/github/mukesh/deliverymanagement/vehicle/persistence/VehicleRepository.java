package io.github.mukesh.deliverymanagement.vehicle.persistence;

import io.github.mukesh.deliverymanagement.vehicle.models.Vehicle;
import org.springframework.data.jpa.repository.JpaRepository;

public interface VehicleRepository extends JpaRepository<Vehicle, Long> {

    boolean existsByPlateNumber(String plateNumber);
}
