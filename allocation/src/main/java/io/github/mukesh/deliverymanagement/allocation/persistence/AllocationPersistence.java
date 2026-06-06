package io.github.mukesh.deliverymanagement.allocation.persistence;

import io.github.mukesh.deliverymanagement.allocation.models.Allocation;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface AllocationPersistence {

    Page<Allocation> findAll(Pageable pageable);

    Optional<Allocation> findById(Long id);

    List<Allocation> findByShiftId(Long shiftId);

    boolean existsActiveAllocationForVehicle(Long vehicleId, LocalDate date, Long excludeShiftId);

    boolean existsActiveAllocationForDriver(Long driverId, LocalDate date, Long excludeShiftId);

    Allocation save(Allocation allocation);

    void delete(Long id);
}
