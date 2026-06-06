package io.github.mukesh.deliverymanagement.order.dto;

import java.math.BigDecimal;

/**
 * An existing shift already delivering the same product to the same destination
 * with spare capacity remaining on its vehicle.
 * Priority vehicle candidate before assigning a fresh shift.
 */
public record CoLoadOpportunity(Long shiftId, BigDecimal remainingCapacity) {}
