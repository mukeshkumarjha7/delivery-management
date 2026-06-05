package io.github.mukesh.deliverymanagement.shift.persistence;

import io.github.mukesh.deliverymanagement.shift.models.Shift;
import io.github.mukesh.deliverymanagement.shift.models.ShiftStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface ShiftPersistence {

    Page<Shift> findAll(Pageable pageable);

    Optional<Shift> findById(Long id);

    List<Shift> findByDriverId(Long driverId);

    List<Shift> findByStatus(ShiftStatus status);

    boolean hasActiveShift(Long driverId);

    boolean vehicleAlreadyBookedOnDate(Long vehicleId, LocalDate date);

    boolean shiftExistsForDriverOnDate(Long driverId, LocalDate date);

    Shift save(Shift shift);

    void delete(Long id);
}
