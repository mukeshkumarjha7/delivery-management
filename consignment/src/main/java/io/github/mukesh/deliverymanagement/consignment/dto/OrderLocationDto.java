package io.github.mukesh.deliverymanagement.consignment.dto;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * Current location of an order, resolved via its associated trip:
 *   GPS       – order has an active (IN_PROGRESS) trip; position from the trip vehicle's live GPS.
 *   IN_TRANSIT – order trip is planned/dispatched but not started; shows fromLocation.
 *   DELIVERED – order has a completed trip; position is the toLocation.
 *   UNKNOWN   – no trip found for this order.
 */
public record OrderLocationDto(
        Long orderId,
        Long tripId,
        Long driverId,
        String driverName,
        String source,
        BigDecimal latitude,
        BigDecimal longitude,
        String vehiclePlate,
        String locationName,
        Instant gpsRecordedAt
) {}
