package io.github.mukesh.deliverymanagement.module.shift;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ShiftRepository extends JpaRepository<Shift, Long> {

    List<Shift> findByDriverId(Long driverId);

    boolean existsByDriverIdAndStatus(Long driverId, ShiftStatus status);
}
