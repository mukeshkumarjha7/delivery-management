package io.github.mukesh.deliverymanagement.order.dto;

import java.math.BigDecimal;

/** One vehicle's portion of a multi-vehicle delivery plan. */
public record VehicleAssignment(Long shiftId, BigDecimal quantity) {}
