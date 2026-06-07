package io.github.mukesh.deliverymanagement.tracking.controller;

import io.github.mukesh.deliverymanagement.tracking.dto.TrackingPingDto;
import io.github.mukesh.deliverymanagement.tracking.service.TrackingBufferService;
import io.github.mukesh.deliverymanagement.tracking.service.TrackingLocationService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.math.BigDecimal;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TrackingLocationControllerTest {

    @Mock private TrackingBufferService trackingBufferService;
    @Mock private TrackingLocationService trackingLocationService;
    @InjectMocks private TrackingLocationController controller;

    private TrackingPingDto makePing(boolean withTimestamp) {
        Instant ts = withTimestamp ? Instant.now() : null;
        return new TrackingPingDto(5L, 100L,
                new BigDecimal("25.000000"), new BigDecimal("55.000000"), ts);
    }

    @Test
    void recordLocation_activeShift_returns202AndBuffers() {
        TrackingPingDto ping = makePing(true);
        when(trackingLocationService.isShiftActive(100L)).thenReturn(true);

        var resp = controller.recordLocation(ping);

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.ACCEPTED);
        assertThat(resp.getBody().message()).isEqualTo("Location buffered");
        verify(trackingBufferService).buffer(ping);
    }

    @Test
    void recordLocation_inactiveShift_returns202WithNoActiveShiftMessage() {
        TrackingPingDto ping = makePing(true);
        when(trackingLocationService.isShiftActive(100L)).thenReturn(false);

        var resp = controller.recordLocation(ping);

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.ACCEPTED);
        assertThat(resp.getBody().message()).contains("No active shift");
        verify(trackingBufferService, never()).buffer(any());
    }

    @Test
    void recordLocation_withoutTimestamp_injectsCurrentTime() {
        TrackingPingDto pingWithoutTime = makePing(false);
        when(trackingLocationService.isShiftActive(100L)).thenReturn(true);

        controller.recordLocation(pingWithoutTime);

        verify(trackingBufferService).buffer(argThat(p -> p.recordedAt() != null));
    }
}
