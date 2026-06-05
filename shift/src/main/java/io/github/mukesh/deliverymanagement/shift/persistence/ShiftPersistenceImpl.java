package io.github.mukesh.deliverymanagement.shift.persistence;

import io.github.mukesh.deliverymanagement.shift.models.Shift;
import io.github.mukesh.deliverymanagement.shift.models.ShiftStatus;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public class ShiftPersistenceImpl implements ShiftPersistence {

    @Autowired
    private ShiftRepository shiftRepository;

    @Override
    public Page<Shift> findAll(Pageable pageable) { return shiftRepository.findAll(pageable); }

    @Override
    public Optional<Shift> findById(Long id) { return shiftRepository.findById(id); }

    @Override
    public List<Shift> findByDriverId(Long driverId) { return shiftRepository.findByDriverId(driverId); }

    @Override
    public List<Shift> findByStatus(ShiftStatus status) { return shiftRepository.findByStatus(status); }

    @Override
    public boolean hasActiveShift(Long driverId) {
        return shiftRepository.existsByDriverIdAndStatus(driverId, ShiftStatus.ACTIVE);
    }

    @Override
    public boolean vehicleAlreadyBookedOnDate(Long vehicleId, LocalDate date) {
        return shiftRepository.existsByVehicleIdAndShiftDate(vehicleId, date);
    }

    @Override
    public boolean shiftExistsForDriverOnDate(Long driverId, LocalDate date) {
        return shiftRepository.existsByDriverIdAndShiftDate(driverId, date);
    }

    @Override
    public Shift save(Shift shift) { return shiftRepository.save(shift); }

    @Override
    public void delete(Long id) { shiftRepository.deleteById(id); }
}
