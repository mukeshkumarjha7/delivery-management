package io.github.mukesh.deliverymanagement.module.vehicle;

import java.util.List;
import java.util.Optional;

public interface VehiclePersistence {

    List<Vehicle> findAll();

    Optional<Vehicle> findById(Long id);

    boolean existsByPlateNumber(String plateNumber);

    Vehicle save(Vehicle vehicle);
}
