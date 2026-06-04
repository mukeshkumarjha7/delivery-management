package io.github.mukesh.deliverymanagement.allocation;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AllocationRepository extends JpaRepository<Allocation, Long> {

    List<Allocation> findByShiftId(Long shiftId);
}
