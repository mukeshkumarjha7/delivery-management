package io.github.mukesh.deliverymanagement.order.dto;

import io.github.mukesh.deliverymanagement.order.models.OrderItem;

import java.math.BigDecimal;
import java.time.Instant;

public record OrderItemDto(
        Long id,
        Long productId,
        String productName,
        BigDecimal assignedQuantity,
        BigDecimal deliveredQuantity,
        Instant createdAt,
        Instant updatedAt
) {
    public static OrderItemDto from(OrderItem item) {
        return new OrderItemDto(
                item.getId(),
                item.getProductId(),
                item.getProduct() != null ? item.getProduct().getName() : null,
                item.getAssignedQuantity(),
                item.getDeliveredQuantity(),
                item.getCreatedAt(),
                item.getUpdatedAt()
        );
    }
}
