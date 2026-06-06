package io.github.mukesh.deliverymanagement.allocation.persistence;

import io.github.mukesh.deliverymanagement.allocation.models.Allocation;
import io.github.mukesh.deliverymanagement.allocation.models.AllocationStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

public interface AllocationRepository extends JpaRepository<Allocation, Long> {

    List<Allocation> findByShiftId(Long shiftId);

    @Query("SELECT COUNT(a) FROM Allocation a " +
           "WHERE a.shift.vehicle.id = :vehicleId " +
           "AND a.shift.shiftDate = :date " +
           "AND a.status IN :statuses " +
           "AND a.shift.id <> :excludeShiftId")
    long countActiveForVehicle(@Param("vehicleId") Long vehicleId,
                               @Param("date") LocalDate date,
                               @Param("statuses") List<AllocationStatus> statuses,
                               @Param("excludeShiftId") Long excludeShiftId);

    @Query("SELECT COUNT(a) FROM Allocation a " +
           "WHERE a.shift.driver.id = :driverId " +
           "AND a.shift.shiftDate = :date " +
           "AND a.status IN :statuses " +
           "AND a.shift.id <> :excludeShiftId")
    long countActiveForDriver(@Param("driverId") Long driverId,
                              @Param("date") LocalDate date,
                              @Param("statuses") List<AllocationStatus> statuses,
                              @Param("excludeShiftId") Long excludeShiftId);
}
