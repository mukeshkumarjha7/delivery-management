package io.github.mukesh.deliverymanagement.gps.controller;

import io.github.mukesh.deliverymanagement.gps.dto.FleetStatusDto;
import io.github.mukesh.deliverymanagement.gps.dto.GpsPingDto;
import io.github.mukesh.deliverymanagement.gps.service.GpsBufferService;
import io.github.mukesh.deliverymanagement.gps.service.GpsLocationService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class GpsLocationControllerTest {

    @Mock private GpsBufferService gpsBufferService;
    @Mock private GpsLocationService gpsLocationService;
    @InjectMocks private GpsLocationController controller;

    private GpsPingDto makePing(boolean withTimestamp) {
        Instant ts = withTimestamp ? Instant.now() : null;
        return new GpsPingDto(5L, 100L,
                new BigDecimal("25.000000"), new BigDecimal("55.000000"), ts);
    }

    @Test
    void recordLocation_activeShift_returns202AndBuffers() {
        GpsPingDto ping = makePing(true);
        when(gpsLocationService.isShiftActive(100L)).thenReturn(true);

        var resp = controller.recordLocation(ping);

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.ACCEPTED);
        assertThat(resp.getBody().message()).isEqualTo("Location buffered");
        verify(gpsBufferService).buffer(ping);
    }

    @Test
    void recordLocation_inactiveShift_returns202WithNoActiveShiftMessage() {
        GpsPingDto ping = makePing(true);
        when(gpsLocationService.isShiftActive(100L)).thenReturn(false);

        var resp = controller.recordLocation(ping);

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.ACCEPTED);
        assertThat(resp.getBody().message()).contains("No active shift");
        verify(gpsBufferService, never()).buffer(any());
    }

    @Test
    void recordLocation_withoutTimestamp_injectsCurrentTime() {
        GpsPingDto pingWithoutTime = makePing(false);
        when(gpsLocationService.isShiftActive(100L)).thenReturn(true);

        controller.recordLocation(pingWithoutTime);

        verify(gpsBufferService).buffer(argThat(p -> p.recordedAt() != null));
    }

    @Test
    void fleetStatus_returns200WithList() {
        FleetStatusDto dto = new FleetStatusDto(100L, 5L, "ABC-001", 1L, "John", null, null, null);
        when(gpsLocationService.getFleetStatus()).thenReturn(List.of(dto));

        var resp = controller.fleetStatus();

        assertThat(resp.getStatusCode().value()).isEqualTo(200);
        assertThat(resp.getBody().data()).hasSize(1);
    }

    @Test
    void fleetStatus_noActiveShifts_returnsEmptyList() {
        when(gpsLocationService.getFleetStatus()).thenReturn(List.of());

        var resp = controller.fleetStatus();

        assertThat(resp.getStatusCode().value()).isEqualTo(200);
        assertThat(resp.getBody().data()).isEmpty();
    }
}
