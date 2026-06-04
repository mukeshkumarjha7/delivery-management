package io.github.mukesh.deliverymanagement.module.gps;

import java.math.BigDecimal;
import java.time.Instant;

public record GpsPingDto(
        Long vehicleId,
        Long shiftId,
        BigDecimal latitude,
        BigDecimal longitude,
        Instant recordedAt
) {}
