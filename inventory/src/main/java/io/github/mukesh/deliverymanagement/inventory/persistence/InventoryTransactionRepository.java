package io.github.mukesh.deliverymanagement.inventory.persistence;

import io.github.mukesh.deliverymanagement.inventory.models.InventoryTransaction;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface InventoryTransactionRepository extends JpaRepository<InventoryTransaction, Long> {

    List<InventoryTransaction> findByInventoryIdOrderByTxDateDesc(Long inventoryId);

    List<InventoryTransaction> findByInventoryIdAndTxDateOrderByCreatedAtDesc(Long inventoryId, LocalDate txDate);
}
