package io.github.mukesh.deliverymanagement.allocation.persistence;

import io.github.mukesh.deliverymanagement.allocation.models.Allocation;
import io.github.mukesh.deliverymanagement.allocation.models.AllocationStatus;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public class AllocationPersistenceImpl implements AllocationPersistence {

    @Autowired
    private AllocationRepository allocationRepository;

    @Override
    public Page<Allocation> findAll(Pageable pageable) {
        return allocationRepository.findAll(pageable);
    }

    @Override
    public Optional<Allocation> findById(Long id) {
        return allocationRepository.findById(id);
    }

    @Override
    public List<Allocation> findByShiftId(Long shiftId) {
        return allocationRepository.findByShiftId(shiftId);
    }

    @Override
    public boolean existsActiveAllocationForVehicle(Long vehicleId, LocalDate date, Long excludeShiftId) {
        return allocationRepository.countActiveForVehicle(vehicleId, date,
                List.of(AllocationStatus.PENDING, AllocationStatus.LOADED), excludeShiftId) > 0;
    }

    @Override
    public boolean existsActiveAllocationForDriver(Long driverId, LocalDate date, Long excludeShiftId) {
        return allocationRepository.countActiveForDriver(driverId, date,
                List.of(AllocationStatus.PENDING, AllocationStatus.LOADED), excludeShiftId) > 0;
    }

    @Override
    public Allocation save(Allocation allocation) {
        return allocationRepository.save(allocation);
    }

    @Override
    public void delete(Long id) {
        allocationRepository.deleteById(id);
    }
}
