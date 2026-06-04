package io.github.mukesh.deliverymanagement.shift;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface ShiftPersistence {

    List<Shift> findAll();

    Optional<Shift> findById(Long id);

    List<Shift> findByDriverId(Long driverId);

    List<Shift> findByStatus(ShiftStatus status);

    boolean hasActiveShift(Long driverId);

    boolean vehicleAlreadyBookedOnDate(Long vehicleId, LocalDate date);

    boolean shiftExistsForDriverOnDate(Long driverId, LocalDate date);

    Shift save(Shift shift);
}
