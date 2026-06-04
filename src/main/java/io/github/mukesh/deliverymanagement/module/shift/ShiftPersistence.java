package io.github.mukesh.deliverymanagement.module.shift;

import java.util.List;
import java.util.Optional;

public interface ShiftPersistence {

    List<Shift> findAll();

    Optional<Shift> findById(Long id);

    List<Shift> findByDriverId(Long driverId);

    boolean hasActiveShift(Long driverId);

    Shift save(Shift shift);
}
