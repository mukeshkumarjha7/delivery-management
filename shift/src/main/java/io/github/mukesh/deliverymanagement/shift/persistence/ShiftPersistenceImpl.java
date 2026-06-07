package io.github.mukesh.deliverymanagement.shift.persistence;

import io.github.mukesh.deliverymanagement.shift.models.Shift;
import io.github.mukesh.deliverymanagement.shift.models.ShiftStatus;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.time.LocalTime;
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
    public Optional<Shift> findByDriverIdAndDate(Long driverId, LocalDate date) {
        return shiftRepository.findByDriverIdAndShiftDate(driverId, date);
    }

    @Override
    public List<Shift> findByDriverIdAndMonth(Long driverId, int year, int month) {
        LocalDate start = LocalDate.of(year, month, 1);
        LocalDate end   = start.withDayOfMonth(start.lengthOfMonth());
        return shiftRepository.findByDriverIdAndShiftDateBetween(driverId, start, end);
    }

    @Override
    public List<Shift> findByShiftDate(LocalDate date) {
        return shiftRepository.findByShiftDateAndStatusNot(date, ShiftStatus.CANCELLED);
    }

    @Override
    public List<Shift> findByStatus(ShiftStatus status) { return shiftRepository.findByStatus(status); }

    @Override
    public boolean hasActiveShift(Long driverId) {
        return shiftRepository.existsByDriverIdAndStatus(driverId, ShiftStatus.ACTIVE);
    }

    @Override
    public boolean shiftExistsForDriverOnDate(Long driverId, LocalDate date) {
        return shiftRepository.existsByDriverIdAndShiftDate(driverId, date);
    }

    @Override
    public List<Shift> findScheduledShiftsMatchingWindow(LocalDate date, LocalTime startTime, LocalTime endTime, Long hubLocationId) {
        return shiftRepository.findScheduledShiftsMatchingWindow(date, startTime, endTime, hubLocationId);
    }

    @Override
    public List<Shift> findAllByIds(List<Long> ids) {
        return ids.isEmpty() ? List.of() : shiftRepository.findAllById(ids);
    }

    @Override
    public Shift save(Shift shift) { return shiftRepository.save(shift); }

    @Override
    public void delete(Long id) { shiftRepository.deleteById(id); }
}
