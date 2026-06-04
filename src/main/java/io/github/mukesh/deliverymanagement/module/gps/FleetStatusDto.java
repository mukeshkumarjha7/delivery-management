package io.github.mukesh.deliverymanagement.module.gps;

import java.math.BigDecimal;
import java.time.Instant;

public record FleetStatusDto(
        Long shiftId,
        Long vehicleId,
        String plateNumber,
        Long driverId,
        String driverName,
        BigDecimal latitude,
        BigDecimal longitude,
        Instant recordedAt
) {}
