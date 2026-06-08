package io.github.mukesh.deliverymanagement.order.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.github.mukesh.deliverymanagement.order.models.Order;
import io.github.mukesh.deliverymanagement.order.models.OrderStatus;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

public record OrderDto(
        Long id,
        Long sourceLocationId,
        String sourceLocationName,
        Long destinationLocationId,
        String destinationLocationName,
        LocalDate requestedDate,
        @JsonFormat(pattern = "HH:mm") LocalTime requestedStartTime,
        @JsonFormat(pattern = "HH:mm") LocalTime requestedEndTime,
        Long shiftId,
        OrderStatus status,
        String failureReason,
        List<OrderItemDto> items,
        Instant createdAt,
        Instant updatedAt
) {
    public static OrderDto from(Order order) {
        return new OrderDto(
                order.getId(),
                order.getSourceLocationId(),
                order.getSourceLocation() != null ? order.getSourceLocation().getName() : null,
                order.getDestinationLocationId(),
                order.getDestinationLocation() != null ? order.getDestinationLocation().getName() : null,
                order.getRequestedDate(),
                order.getRequestedStartTime(),
                order.getRequestedEndTime(),
                order.getShiftId(),
                order.getStatus(),
                order.getFailureReason(),
                order.getItems().stream().map(OrderItemDto::from).toList(),
                order.getCreatedAt(),
                order.getUpdatedAt()
        );
    }
}
