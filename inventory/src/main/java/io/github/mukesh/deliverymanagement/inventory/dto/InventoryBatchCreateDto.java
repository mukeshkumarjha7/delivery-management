package io.github.mukesh.deliverymanagement.inventory.dto;

import java.math.BigDecimal;
import java.util.List;

/**
 * Request body for POST /api/inventory/batch.
 *
 * Creates or updates inventory for multiple products at a single location in one transaction.
 * If an inventory entry already exists for the location + product combination, the quantity
 * is added to the existing balance (restock). If not, a new entry is created.
 */
public record InventoryBatchCreateDto(
        Long locationId,
        List<ItemDto> items
) {
    /** productName is used as-is; if no product with that name exists, one is created automatically. */
    public record ItemDto(String productName, BigDecimal quantityGallons) {}
}
