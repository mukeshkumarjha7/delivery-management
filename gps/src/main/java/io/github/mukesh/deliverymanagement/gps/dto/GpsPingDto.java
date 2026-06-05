package io.github.mukesh.deliverymanagement.gps.dto;

import java.math.BigDecimal;
import java.time.Instant;

public record GpsPingDto(
        Long vehicleId,
        Long shiftId,
        BigDecimal latitude,
        BigDecimal longitude,
        Instant recordedAt
) {}
