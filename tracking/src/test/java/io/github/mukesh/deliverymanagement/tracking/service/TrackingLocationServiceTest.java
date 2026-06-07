package io.github.mukesh.deliverymanagement.tracking.service;

import io.github.mukesh.deliverymanagement.common.exception.ResourceNotFoundException;
import io.github.mukesh.deliverymanagement.driver.models.Driver;
import io.github.mukesh.deliverymanagement.shift.models.Shift;
import io.github.mukesh.deliverymanagement.shift.service.ShiftService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDate;
import java.time.LocalTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TrackingLocationServiceTest {

    @Mock private TrackingBufferService trackingBufferService;
    @Mock private ShiftService shiftService;

    @InjectMocks
    private TrackingLocationService trackingLocationService;

    private Shift makeActiveShift() {
        Driver driver = new Driver("John", "LIC001", "555");
        ReflectionTestUtils.setField(driver, "id", 1L);

        Shift shift = new Shift(LocalDate.now(), LocalTime.of(8, 0), LocalTime.of(16, 0));
        ReflectionTestUtils.setField(shift, "id", 100L);
        shift.assignDriver(driver);
        shift.start();
        return shift;
    }

    // ─── isShiftActive ────────────────────────────────────────────────────────

    @Test
    void isShiftActive_activeShift_returnsTrue() {
        when(shiftService.findById(100L)).thenReturn(makeActiveShift());

        assertThat(trackingLocationService.isShiftActive(100L)).isTrue();
    }

    @Test
    void isShiftActive_scheduledShift_returnsFalse() {
        Driver driver = new Driver("John", "LIC001", "555");
        Shift scheduled = new Shift(LocalDate.now(), LocalTime.of(8, 0), LocalTime.of(16, 0));
        scheduled.assignDriver(driver);
        when(shiftService.findById(200L)).thenReturn(scheduled);

        assertThat(trackingLocationService.isShiftActive(200L)).isFalse();
    }

    @Test
    void isShiftActive_shiftNotFound_returnsFalse() {
        when(shiftService.findById(999L)).thenThrow(new ResourceNotFoundException("Shift", 999L));

        assertThat(trackingLocationService.isShiftActive(999L)).isFalse();
    }

    @Test
    void isShiftActive_completedShift_returnsFalse() {
        Shift shift = makeActiveShift();
        shift.complete();
        when(shiftService.findById(100L)).thenReturn(shift);

        assertThat(trackingLocationService.isShiftActive(100L)).isFalse();
    }
}
