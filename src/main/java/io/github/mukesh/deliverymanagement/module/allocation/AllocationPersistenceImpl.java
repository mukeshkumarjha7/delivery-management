package io.github.mukesh.deliverymanagement.module.allocation;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public class AllocationPersistenceImpl implements AllocationPersistence {

    @Autowired
    private AllocationRepository allocationRepository;

    @Override
    public List<Allocation> findAll() {
        return allocationRepository.findAll();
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
    public Allocation save(Allocation allocation) {
        return allocationRepository.save(allocation);
    }
}
