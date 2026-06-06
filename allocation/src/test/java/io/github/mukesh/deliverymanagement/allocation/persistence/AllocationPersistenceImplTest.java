package io.github.mukesh.deliverymanagement.allocation.persistence;

import io.github.mukesh.deliverymanagement.allocation.models.Allocation;
import io.github.mukesh.deliverymanagement.allocation.models.AllocationStatus;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AllocationPersistenceImplTest {

    @Mock private AllocationRepository allocationRepository;
    @InjectMocks private AllocationPersistenceImpl impl;

    @Test
    void findAll_delegatesToRepository() {
        var page = new PageImpl<>(List.<Allocation>of());
        when(allocationRepository.findAll(PageRequest.of(0, 10))).thenReturn(page);
        assertThat(impl.findAll(PageRequest.of(0, 10))).isEqualTo(page);
    }

    @Test
    void findById_delegatesToRepository() {
        Allocation a = new Allocation(new BigDecimal("100"));
        when(allocationRepository.findById(1L)).thenReturn(Optional.of(a));
        assertThat(impl.findById(1L)).contains(a);
    }

    @Test
    void findById_notFound_returnsEmpty() {
        when(allocationRepository.findById(99L)).thenReturn(Optional.empty());
        assertThat(impl.findById(99L)).isEmpty();
    }

    @Test
    void findByShiftId_delegatesToRepository() {
        when(allocationRepository.findByShiftId(1L)).thenReturn(List.of());
        assertThat(impl.findByShiftId(1L)).isEmpty();
    }

    @Test
    void save_delegatesToRepository() {
        Allocation a = new Allocation(new BigDecimal("100"));
        when(allocationRepository.save(a)).thenReturn(a);
        assertThat(impl.save(a)).isEqualTo(a);
    }

    @Test
    void delete_delegatesToRepository() {
        impl.delete(1L);
        verify(allocationRepository).deleteById(1L);
    }

    @Test
    void existsActiveAllocationForVehicle_true_delegatesToRepository() {
        LocalDate date = LocalDate.of(2026, 6, 6);
        List<AllocationStatus> active = List.of(AllocationStatus.PENDING, AllocationStatus.LOADED);
        when(allocationRepository.countActiveForVehicle(5L, date, active, 1L)).thenReturn(1L);
        assertThat(impl.existsActiveAllocationForVehicle(5L, date, 1L)).isTrue();
    }

    @Test
    void existsActiveAllocationForVehicle_false_delegatesToRepository() {
        LocalDate date = LocalDate.of(2026, 6, 6);
        List<AllocationStatus> active = List.of(AllocationStatus.PENDING, AllocationStatus.LOADED);
        when(allocationRepository.countActiveForVehicle(5L, date, active, 1L)).thenReturn(0L);
        assertThat(impl.existsActiveAllocationForVehicle(5L, date, 1L)).isFalse();
    }

    @Test
    void existsActiveAllocationForDriver_true_delegatesToRepository() {
        LocalDate date = LocalDate.of(2026, 6, 6);
        List<AllocationStatus> active = List.of(AllocationStatus.PENDING, AllocationStatus.LOADED);
        when(allocationRepository.countActiveForDriver(9L, date, active, 2L)).thenReturn(2L);
        assertThat(impl.existsActiveAllocationForDriver(9L, date, 2L)).isTrue();
    }

    @Test
    void existsActiveAllocationForDriver_false_delegatesToRepository() {
        LocalDate date = LocalDate.of(2026, 6, 6);
        List<AllocationStatus> active = List.of(AllocationStatus.PENDING, AllocationStatus.LOADED);
        when(allocationRepository.countActiveForDriver(9L, date, active, 2L)).thenReturn(0L);
        assertThat(impl.existsActiveAllocationForDriver(9L, date, 2L)).isFalse();
    }
}
