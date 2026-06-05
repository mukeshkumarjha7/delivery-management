package io.github.mukesh.deliverymanagement.inventory;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

public record InventoryTransactionDto(
        Long id,
        InventoryTransactionType type,
        BigDecimal quantity,
        LocalDate txDate,
        String note,
        Instant createdAt
) {
    static InventoryTransactionDto from(InventoryTransaction t) {
        return new InventoryTransactionDto(
                t.getId(), t.getType(), t.getQuantity(),
                t.getTxDate(), t.getNote(), t.getCreatedAt());
    }
}
