package io.github.mukesh.deliverymanagement.allocation.persistence;

import io.github.mukesh.deliverymanagement.allocation.models.Allocation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AllocationRepository extends JpaRepository<Allocation, Long> {

    List<Allocation> findByShiftId(Long shiftId);
}
