package io.github.mukesh.deliverymanagement.shift.persistence;

import io.github.mukesh.deliverymanagement.shift.models.Shift;
import io.github.mukesh.deliverymanagement.shift.models.ShiftStatus;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ShiftPersistenceImplTest {

    @Mock private ShiftRepository shiftRepository;
    @InjectMocks private ShiftPersistenceImpl impl;

    private Shift shift() { return new Shift(LocalDate.now(), LocalTime.of(8, 0), LocalTime.of(16, 0)); }

    @Test
    void findAll_delegatesToRepository() {
        var page = new PageImpl<>(List.of(shift()));
        when(shiftRepository.findAll(PageRequest.of(0, 10))).thenReturn(page);
        assertThat(impl.findAll(PageRequest.of(0, 10))).isEqualTo(page);
    }

    @Test
    void findById_delegatesToRepository() {
        Shift s = shift();
        when(shiftRepository.findById(1L)).thenReturn(Optional.of(s));
        assertThat(impl.findById(1L)).contains(s);
    }

    @Test
    void findById_notFound_returnsEmpty() {
        when(shiftRepository.findById(99L)).thenReturn(Optional.empty());
        assertThat(impl.findById(99L)).isEmpty();
    }

    @Test
    void findByDriverId_delegatesToRepository() {
        Shift s = shift();
        when(shiftRepository.findByDriverId(1L)).thenReturn(List.of(s));
        assertThat(impl.findByDriverId(1L)).containsExactly(s);
    }

    @Test
    void findByStatus_delegatesToRepository() {
        Shift s = shift();
        when(shiftRepository.findByStatus(ShiftStatus.SCHEDULED)).thenReturn(List.of(s));
        assertThat(impl.findByStatus(ShiftStatus.SCHEDULED)).containsExactly(s);
    }

    @Test
    void hasActiveShift_delegatesToRepository() {
        when(shiftRepository.existsByDriverIdAndStatus(1L, ShiftStatus.ACTIVE)).thenReturn(true);
        assertThat(impl.hasActiveShift(1L)).isTrue();
    }

    @Test
    void vehicleAlreadyBookedOnDate_delegatesToRepository() {
        LocalDate date = LocalDate.now();
        when(shiftRepository.existsByVehicleIdAndShiftDate(5L, date)).thenReturn(true);
        assertThat(impl.vehicleAlreadyBookedOnDate(5L, date)).isTrue();
    }

    @Test
    void shiftExistsForDriverOnDate_delegatesToRepository() {
        LocalDate date = LocalDate.now();
        when(shiftRepository.existsByDriverIdAndShiftDate(1L, date)).thenReturn(false);
        assertThat(impl.shiftExistsForDriverOnDate(1L, date)).isFalse();
    }

    @Test
    void save_delegatesToRepository() {
        Shift s = shift();
        when(shiftRepository.save(s)).thenReturn(s);
        assertThat(impl.save(s)).isEqualTo(s);
    }

    @Test
    void delete_delegatesToRepository() {
        impl.delete(1L);
        verify(shiftRepository).deleteById(1L);
    }
}
