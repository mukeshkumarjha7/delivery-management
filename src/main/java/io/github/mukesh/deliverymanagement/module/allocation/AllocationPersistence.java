package io.github.mukesh.deliverymanagement.module.allocation;

import java.util.List;
import java.util.Optional;

public interface AllocationPersistence {

    List<Allocation> findAll();

    Optional<Allocation> findById(Long id);

    List<Allocation> findByShiftId(Long shiftId);

    Allocation save(Allocation allocation);
}
