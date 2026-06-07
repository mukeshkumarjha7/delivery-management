package io.github.mukesh.deliverymanagement.consignment.dto;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * Current location of a driver, resolved via two options:
 *   GPS       – driver has an active trip; position is from the trip vehicle's live GPS feed.
 *   LAST_TRIP – driver has no active trip; position is the toLocation of their most recent
 *               completed trip (a hub or terminal, not real-time).
 *   UNKNOWN   – driver has neither an active trip nor any completed trip history.
 */
public record DriverLocationDto(
        Long driverId,
        String driverName,
        Long shiftId,
        String source,
        BigDecimal latitude,
        BigDecimal longitude,
        Long vehicleId,
        String vehiclePlate,
        Long tripId,
        Long orderId,
        String locationName,
        Instant gpsRecordedAt
) {}
