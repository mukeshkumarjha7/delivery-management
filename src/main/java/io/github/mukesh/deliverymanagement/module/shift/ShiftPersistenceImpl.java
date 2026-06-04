package io.github.mukesh.deliverymanagement.module.shift;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public class ShiftPersistenceImpl implements ShiftPersistence {

    @Autowired
    private ShiftRepository shiftRepository;

    @Override
    public List<Shift> findAll() {
        return shiftRepository.findAll();
    }

    @Override
    public Optional<Shift> findById(Long id) {
        return shiftRepository.findById(id);
    }

    @Override
    public List<Shift> findByDriverId(Long driverId) {
        return shiftRepository.findByDriverId(driverId);
    }

    @Override
    public boolean hasActiveShift(Long driverId) {
        return shiftRepository.existsByDriverIdAndStatus(driverId, ShiftStatus.ACTIVE);
    }

    @Override
    public Shift save(Shift shift) {
        return shiftRepository.save(shift);
    }
}
