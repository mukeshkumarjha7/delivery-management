package io.github.mukesh.deliverymanagement.shift.persistence;

import io.github.mukesh.deliverymanagement.shift.models.Shift;
import io.github.mukesh.deliverymanagement.shift.models.ShiftStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

public interface ShiftPersistence {

    Page<Shift> findAll(Pageable pageable);

    Optional<Shift> findById(Long id);

    List<Shift> findByDriverId(Long driverId);

    Optional<Shift> findByDriverIdAndDate(Long driverId, LocalDate date);

    List<Shift> findByDriverIdAndMonth(Long driverId, int year, int month);

    List<Shift> findByShiftDate(LocalDate date);

    List<Shift> findByStatus(ShiftStatus status);

    boolean hasActiveShift(Long driverId);

    boolean shiftExistsForDriverOnDate(Long driverId, LocalDate date);

    List<Shift> findScheduledShiftsMatchingWindow(LocalDate date, LocalTime startTime, LocalTime endTime, Long hubLocationId);

    List<Shift> findAllByIds(List<Long> ids);

    Shift save(Shift shift);

    void delete(Long id);
}
