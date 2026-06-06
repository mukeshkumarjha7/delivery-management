package io.github.mukesh.deliverymanagement.vehicle.persistence;

import io.github.mukesh.deliverymanagement.vehicle.models.Vehicle;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class VehiclePersistenceImplTest {

    @Mock private VehicleRepository vehicleRepository;
    @InjectMocks private VehiclePersistenceImpl impl;

    private Vehicle v() { return new Vehicle("ABC-001", "Tanker", new BigDecimal("5000")); }

    @Test
    void findAll_delegatesToRepository() {
        var page = new PageImpl<>(List.of(v()));
        when(vehicleRepository.findAll(PageRequest.of(0, 10))).thenReturn(page);
        assertThat(impl.findAll(PageRequest.of(0, 10))).isEqualTo(page);
    }

    @Test
    void findById_delegatesToRepository() {
        Vehicle vehicle = v();
        when(vehicleRepository.findById(1L)).thenReturn(Optional.of(vehicle));
        assertThat(impl.findById(1L)).contains(vehicle);
    }

    @Test
    void findById_notFound_returnsEmpty() {
        when(vehicleRepository.findById(99L)).thenReturn(Optional.empty());
        assertThat(impl.findById(99L)).isEmpty();
    }

    @Test
    void existsByPlateNumber_delegatesToRepository() {
        when(vehicleRepository.existsByPlateNumber("ABC-001")).thenReturn(true);
        assertThat(impl.existsByPlateNumber("ABC-001")).isTrue();
    }

    @Test
    void save_delegatesToRepository() {
        Vehicle vehicle = v();
        when(vehicleRepository.save(vehicle)).thenReturn(vehicle);
        assertThat(impl.save(vehicle)).isEqualTo(vehicle);
    }

    @Test
    void delete_delegatesToRepository() {
        impl.delete(1L);
        verify(vehicleRepository).deleteById(1L);
    }
}
