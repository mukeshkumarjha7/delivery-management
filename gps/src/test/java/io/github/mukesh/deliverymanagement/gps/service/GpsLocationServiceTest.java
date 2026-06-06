package io.github.mukesh.deliverymanagement.gps.service;

import io.github.mukesh.deliverymanagement.common.exception.ResourceNotFoundException;
import io.github.mukesh.deliverymanagement.driver.models.Driver;
import io.github.mukesh.deliverymanagement.gps.dto.FleetStatusDto;
import io.github.mukesh.deliverymanagement.gps.dto.GpsPingDto;
import io.github.mukesh.deliverymanagement.shift.models.Shift;
import io.github.mukesh.deliverymanagement.shift.service.ShiftService;
import io.github.mukesh.deliverymanagement.vehicle.models.Vehicle;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class GpsLocationServiceTest {

    @Mock private GpsBufferService gpsBufferService;
    @Mock private ShiftService shiftService;

    @InjectMocks
    private GpsLocationService gpsLocationService;

    /** Builds an ACTIVE shift with a driver (no User needed) and vehicle. */
    private Shift makeActiveShiftWithVehicle() {
        Driver driver = new Driver("John", "LIC001", "555");
        ReflectionTestUtils.setField(driver, "id", 1L);

        Vehicle vehicle = new Vehicle("ABC-001", "Truck", new BigDecimal("5000"));
        ReflectionTestUtils.setField(vehicle, "id", 5L);

        Shift shift = new Shift(LocalDate.now(), LocalTime.of(8, 0), LocalTime.of(16, 0));
        ReflectionTestUtils.setField(shift, "id", 100L);
        shift.assignDriver(driver);
        shift.assignVehicle(vehicle);
        shift.start();
        return shift;
    }

    private Shift makeShiftWithoutVehicle() {
        Driver driver = new Driver("John", "LIC001", "555");
        driver.assignUser(null);
        Shift shift = new Shift(LocalDate.now(), LocalTime.of(8, 0), LocalTime.of(16, 0));
        shift.assignDriver(driver);
        shift.start();
        return shift;
    }

    // ─── isShiftActive ────────────────────────────────────────────────────────

    @Test
    void isShiftActive_activeShift_returnsTrue() {
        when(shiftService.findById(100L)).thenReturn(makeActiveShiftWithVehicle());

        assertThat(gpsLocationService.isShiftActive(100L)).isTrue();
    }

    @Test
    void isShiftActive_scheduledShift_returnsFalse() {
        Driver driver = new Driver("John", "LIC001", "555");
        Shift scheduled = new Shift(LocalDate.now(), LocalTime.of(8, 0), LocalTime.of(16, 0));
        scheduled.assignDriver(driver);
        when(shiftService.findById(200L)).thenReturn(scheduled);

        assertThat(gpsLocationService.isShiftActive(200L)).isFalse();
    }

    @Test
    void isShiftActive_shiftNotFound_returnsFalse() {
        when(shiftService.findById(999L)).thenThrow(new ResourceNotFoundException("Shift", 999L));

        assertThat(gpsLocationService.isShiftActive(999L)).isFalse();
    }

    @Test
    void isShiftActive_completedShift_returnsFalse() {
        Shift shift = makeActiveShiftWithVehicle();
        shift.complete();
        when(shiftService.findById(100L)).thenReturn(shift);

        assertThat(gpsLocationService.isShiftActive(100L)).isFalse();
    }

    // ─── getFleetStatus ───────────────────────────────────────────────────────

    @Test
    void getFleetStatus_activeShiftWithGps_returnsDto() {
        Shift shift = makeActiveShiftWithVehicle();
        GpsPingDto ping = new GpsPingDto(5L, 100L,
                new BigDecimal("25.000000"), new BigDecimal("55.000000"), Instant.now());
        when(shiftService.findActive()).thenReturn(List.of(shift));
        when(gpsBufferService.getCurrentPosition(5L)).thenReturn(Optional.of(ping));

        List<FleetStatusDto> result = gpsLocationService.getFleetStatus();

        assertThat(result).hasSize(1);
        assertThat(result.get(0).vehicleId()).isEqualTo(5L);
        assertThat(result.get(0).latitude()).isEqualByComparingTo("25.000000");
        assertThat(result.get(0).longitude()).isEqualByComparingTo("55.000000");
    }

    @Test
    void getFleetStatus_noGpsPing_returnsNullLatLon() {
        Shift shift = makeActiveShiftWithVehicle();
        when(shiftService.findActive()).thenReturn(List.of(shift));
        when(gpsBufferService.getCurrentPosition(5L)).thenReturn(Optional.empty());

        List<FleetStatusDto> result = gpsLocationService.getFleetStatus();

        assertThat(result).hasSize(1);
        assertThat(result.get(0).latitude()).isNull();
        assertThat(result.get(0).longitude()).isNull();
    }

    @Test
    void getFleetStatus_noActiveShifts_returnsEmpty() {
        when(shiftService.findActive()).thenReturn(List.of());

        assertThat(gpsLocationService.getFleetStatus()).isEmpty();
    }

    @Test
    void getFleetStatus_shiftWithoutVehicle_isExcluded() {
        when(shiftService.findActive()).thenReturn(List.of(makeShiftWithoutVehicle()));

        assertThat(gpsLocationService.getFleetStatus()).isEmpty();
        verify(gpsBufferService, never()).getCurrentPosition(any());
    }

    @Test
    void getFleetStatus_driverDetailsPopulated() {
        Shift shift = makeActiveShiftWithVehicle();
        when(shiftService.findActive()).thenReturn(List.of(shift));
        when(gpsBufferService.getCurrentPosition(5L)).thenReturn(Optional.empty());

        List<FleetStatusDto> result = gpsLocationService.getFleetStatus();

        assertThat(result.get(0).driverName()).isEqualTo("John");
        assertThat(result.get(0).plateNumber()).isEqualTo("ABC-001");
        assertThat(result.get(0).driverId()).isEqualTo(1L);
    }
}
