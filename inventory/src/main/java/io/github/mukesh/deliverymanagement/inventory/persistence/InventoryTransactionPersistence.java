package io.github.mukesh.deliverymanagement.inventory.persistence;

import io.github.mukesh.deliverymanagement.inventory.models.InventoryTransaction;

import java.time.LocalDate;
import java.util.List;

public interface InventoryTransactionPersistence {

    List<InventoryTransaction> findByInventoryId(Long inventoryId);

    List<InventoryTransaction> findByInventoryIdAndDate(Long inventoryId, LocalDate date);

    InventoryTransaction save(InventoryTransaction transaction);
}
