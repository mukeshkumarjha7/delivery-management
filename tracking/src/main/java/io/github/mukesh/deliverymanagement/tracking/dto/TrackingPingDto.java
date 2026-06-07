package io.github.mukesh.deliverymanagement.tracking.dto;

import java.math.BigDecimal;
import java.time.Instant;

public record TrackingPingDto(
        Long vehicleId,
        Long shiftId,
        BigDecimal latitude,
        BigDecimal longitude,
        Instant recordedAt
) {}
