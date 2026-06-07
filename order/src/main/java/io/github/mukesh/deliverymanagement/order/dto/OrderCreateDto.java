package io.github.mukesh.deliverymanagement.order.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

public record OrderCreateDto(
        String sourceName,
        String destinationName,
        LocalDate requestedDate,
        LocalTime requestedStartTime,
        LocalTime requestedEndTime,
        List<ItemDto> items
) {
    public record ItemDto(Long productId, BigDecimal assignedQuantity) {}
}
