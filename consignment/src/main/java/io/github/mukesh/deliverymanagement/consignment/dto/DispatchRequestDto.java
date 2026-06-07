package io.github.mukesh.deliverymanagement.consignment.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

/**
 * All details needed to dispatch an order.
 * Carries a copy of the order's logistics fields so DispatchService has no
 * dependency on the order module — the caller (OrderController) reads the
 * Order entity and projects it here before calling dispatch.
 */
public record DispatchRequestDto(
        Long orderId,
        Long sourceLocationId,
        Long destinationLocationId,
        LocalDate date,
        LocalTime startTime,
        LocalTime endTime,
        List<ItemRequest> items
) {
    public record ItemRequest(Long productId, BigDecimal quantity) {}
}
