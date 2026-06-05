package io.github.mukesh.deliverymanagement.vehicle.persistence;

import io.github.mukesh.deliverymanagement.vehicle.models.Vehicle;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.Optional;

public interface VehiclePersistence {

    Page<Vehicle> findAll(Pageable pageable);

    Optional<Vehicle> findById(Long id);

    boolean existsByPlateNumber(String plateNumber);

    Vehicle save(Vehicle vehicle);

    void delete(Long id);
}
