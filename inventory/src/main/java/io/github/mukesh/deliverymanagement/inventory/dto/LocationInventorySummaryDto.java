package io.github.mukesh.deliverymanagement.inventory.dto;

import io.github.mukesh.deliverymanagement.inventory.models.Inventory;
import io.github.mukesh.deliverymanagement.location.models.Location;

import java.math.BigDecimal;
import java.util.List;

public record LocationInventorySummaryDto(
        Long locationId,
        String locationName,
        String locationType,
        List<ProductInventoryDto> products,
        BigDecimal totalQuantityGallons
) {

    public record ProductInventoryDto(
            Long inventoryId,
            Long productId,
            String productName,
            BigDecimal quantityGallons
    ) {}

    public static LocationInventorySummaryDto from(Location location, List<Inventory> inventories) {
        List<ProductInventoryDto> products = inventories.stream()
                .map(inv -> new ProductInventoryDto(
                        inv.getId(),
                        inv.getProduct().getId(),
                        inv.getProduct().getName(),
                        inv.getQuantityGallons()))
                .toList();
        BigDecimal total = inventories.stream()
                .map(Inventory::getQuantityGallons)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return new LocationInventorySummaryDto(
                location.getId(),
                location.getName(),
                location.getType().name(),
                products,
                total);
    }
}
