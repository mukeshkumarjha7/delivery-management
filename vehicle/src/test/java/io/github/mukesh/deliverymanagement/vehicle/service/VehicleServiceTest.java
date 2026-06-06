package io.github.mukesh.deliverymanagement.vehicle.service;

import io.github.mukesh.deliverymanagement.common.exception.ResourceNotFoundException;
import io.github.mukesh.deliverymanagement.vehicle.models.Vehicle;
import io.github.mukesh.deliverymanagement.vehicle.models.VehicleStatus;
import io.github.mukesh.deliverymanagement.vehicle.persistence.VehiclePersistence;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class VehicleServiceTest {

    @Mock
    private VehiclePersistence vehiclePersistence;

    @InjectMocks
    private VehicleService vehicleService;

    private Vehicle makeVehicle(Long id, String plate) {
        Vehicle v = new Vehicle(plate, "Truck Pro", new BigDecimal("5000"));
        ReflectionTestUtils.setField(v, "id", id);
        return v;
    }

    @Test
    void findAll_returnsPaged() {
        Pageable pageable = PageRequest.of(0, 10);
        when(vehiclePersistence.findAll(pageable))
                .thenReturn(new PageImpl<>(List.of(makeVehicle(1L, "ABC-001"))));

        assertThat(vehicleService.findAll(pageable).getTotalElements()).isEqualTo(1);
    }

    @Test
    void findById_found() {
        Vehicle v = makeVehicle(1L, "ABC-001");
        when(vehiclePersistence.findById(1L)).thenReturn(Optional.of(v));

        assertThat(vehicleService.findById(1L).getPlateNumber()).isEqualTo("ABC-001");
    }

    @Test
    void findById_notFound_throwsResourceNotFoundException() {
        when(vehiclePersistence.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> vehicleService.findById(99L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void create_success() {
        Vehicle v = new Vehicle("XYZ-999", "Van", new BigDecimal("2000"));
        when(vehiclePersistence.existsByPlateNumber("XYZ-999")).thenReturn(false);
        when(vehiclePersistence.save(v)).thenReturn(v);

        Vehicle result = vehicleService.create(v);

        assertThat(result.getPlateNumber()).isEqualTo("XYZ-999");
        assertThat(result.getStatus()).isEqualTo(VehicleStatus.AVAILABLE);
    }

    @Test
    void create_duplicatePlate_throws409() {
        Vehicle v = new Vehicle("ABC-001", "Truck", BigDecimal.TEN);
        when(vehiclePersistence.existsByPlateNumber("ABC-001")).thenReturn(true);

        assertThatThrownBy(() -> vehicleService.create(v))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("already exists");

        verify(vehiclePersistence, never()).save(any());
    }

    @Test
    void update_success() {
        Vehicle existing = makeVehicle(1L, "ABC-001");
        Vehicle updated = new Vehicle("ABC-001", "New Model", new BigDecimal("9000"));
        updated.update("New Model", new BigDecimal("9000"), VehicleStatus.MAINTENANCE);
        when(vehiclePersistence.findById(1L)).thenReturn(Optional.of(existing));
        when(vehiclePersistence.save(existing)).thenReturn(existing);

        vehicleService.update(1L, updated);

        verify(vehiclePersistence).save(existing);
    }

    @Test
    void update_notFound_throwsResourceNotFoundException() {
        when(vehiclePersistence.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> vehicleService.update(99L, new Vehicle("X", "Y", BigDecimal.ONE)))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void delete_success() {
        when(vehiclePersistence.findById(1L)).thenReturn(Optional.of(makeVehicle(1L, "ABC-001")));

        vehicleService.delete(1L);

        verify(vehiclePersistence).delete(1L);
    }

    @Test
    void delete_notFound_throwsResourceNotFoundException() {
        when(vehiclePersistence.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> vehicleService.delete(99L))
                .isInstanceOf(ResourceNotFoundException.class);

        verify(vehiclePersistence, never()).delete(any());
    }
}
