package io.github.mukesh.deliverymanagement.shift;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface ShiftRepository extends JpaRepository<Shift, Long> {

    List<Shift> findByDriverId(Long driverId);

    boolean existsByDriverIdAndStatus(Long driverId, ShiftStatus status);

    boolean existsByVehicleIdAndShiftDate(Long vehicleId, LocalDate shiftDate);

    boolean existsByDriverIdAndShiftDate(Long driverId, LocalDate shiftDate);

    List<Shift> findByStatus(ShiftStatus status);
}
