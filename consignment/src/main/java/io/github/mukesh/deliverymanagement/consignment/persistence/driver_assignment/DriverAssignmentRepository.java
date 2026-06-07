package io.github.mukesh.deliverymanagement.consignment.persistence.driver_assignment;

import io.github.mukesh.deliverymanagement.consignment.models.driver_assignment.DriverAssignment;
import io.github.mukesh.deliverymanagement.driver.models.Driver;
import io.github.mukesh.deliverymanagement.shift.models.Shift;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

public interface DriverAssignmentRepository extends JpaRepository<DriverAssignment, Long> {

    @Query("SELECT da.driver FROM DriverAssignment da WHERE da.location.id = :locationId")
    List<Driver> findDriversByLocationId(Long locationId);

    boolean existsByLocationIdAndDriverId(Long locationId, Long driverId);

    /**
     * Returns SCHEDULED shifts that overlap [startTime, endTime) on date for drivers
     * who are either hub-assigned to locationId or explicitly assigned via DriverAssignment,
     * and who have no non-cancelled trip on date.
     * Replaces three separate calls: findDriversByLocationId + findByHubLocationId + findScheduledShiftsMatchingWindow.
     */
    @Query("""
            SELECT DISTINCT s FROM Shift s
            WHERE s.shiftDate = :date
              AND s.status = io.github.mukesh.deliverymanagement.shift.models.ShiftStatus.SCHEDULED
              AND s.startTime < :endTime AND s.endTime > :startTime
              AND (
                s.driver.hubLocationId = :locationId
                OR EXISTS (
                  SELECT 1 FROM DriverAssignment da
                  WHERE da.driver.id = s.driver.id AND da.location.id = :locationId
                )
              )
              AND NOT EXISTS (
                SELECT 1 FROM Trip t
                WHERE t.driver.id = s.driver.id
                  AND t.tripDate = :date
                  AND t.status <> io.github.mukesh.deliverymanagement.consignment.models.trip.TripStatus.CANCELLED
              )
            """)
    List<Shift> findAvailableShiftsForLocation(
            @Param("date") LocalDate date,
            @Param("startTime") LocalTime startTime,
            @Param("endTime") LocalTime endTime,
            @Param("locationId") Long locationId);
}
