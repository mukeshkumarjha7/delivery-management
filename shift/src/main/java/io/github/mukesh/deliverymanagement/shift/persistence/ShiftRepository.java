package io.github.mukesh.deliverymanagement.shift.persistence;

import io.github.mukesh.deliverymanagement.shift.models.Shift;
import io.github.mukesh.deliverymanagement.shift.models.ShiftStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

public interface ShiftRepository extends JpaRepository<Shift, Long> {

    List<Shift> findByDriverId(Long driverId);

    Optional<Shift> findByDriverIdAndShiftDate(Long driverId, LocalDate shiftDate);

    List<Shift> findByDriverIdAndShiftDateBetween(Long driverId, LocalDate start, LocalDate end);

    List<Shift> findByShiftDateAndStatusNot(LocalDate shiftDate, ShiftStatus status);

    boolean existsByDriverIdAndStatus(Long driverId, ShiftStatus status);

    boolean existsByDriverIdAndShiftDate(Long driverId, LocalDate shiftDate);

    List<Shift> findByStatus(ShiftStatus status);

    /** Drivers with a SCHEDULED shift that overlaps the given time window on date, optionally filtered by hub location. */
    @Query("""
            SELECT s FROM Shift s
            WHERE s.shiftDate = :date
              AND s.status = io.github.mukesh.deliverymanagement.shift.models.ShiftStatus.SCHEDULED
              AND s.startTime < :endTime AND s.endTime > :startTime
              AND (:hubLocationId IS NULL OR s.driver.hubLocationId = :hubLocationId)
            """)
    List<Shift> findScheduledShiftsMatchingWindow(
            @Param("date") LocalDate date,
            @Param("startTime") LocalTime startTime,
            @Param("endTime") LocalTime endTime,
            @Param("hubLocationId") Long hubLocationId);
}
