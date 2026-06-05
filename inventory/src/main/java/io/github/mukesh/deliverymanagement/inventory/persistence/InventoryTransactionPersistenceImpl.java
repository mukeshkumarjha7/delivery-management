package io.github.mukesh.deliverymanagement.inventory.persistence;

import io.github.mukesh.deliverymanagement.inventory.models.InventoryTransaction;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

@Repository
public class InventoryTransactionPersistenceImpl implements InventoryTransactionPersistence {

    @Autowired
    private InventoryTransactionRepository inventoryTransactionRepository;

    @Override
    public List<InventoryTransaction> findByInventoryId(Long inventoryId) {
        return inventoryTransactionRepository.findByInventoryIdOrderByTxDateDesc(inventoryId);
    }

    @Override
    public List<InventoryTransaction> findByInventoryIdAndDate(Long inventoryId, LocalDate date) {
        return inventoryTransactionRepository.findByInventoryIdAndTxDateOrderByCreatedAtDesc(inventoryId, date);
    }

    @Override
    public InventoryTransaction save(InventoryTransaction transaction) {
        return inventoryTransactionRepository.save(transaction);
    }
}
