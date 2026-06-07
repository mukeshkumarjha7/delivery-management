package io.github.mukesh.deliverymanagement.inventory.persistence;

import io.github.mukesh.deliverymanagement.inventory.models.Inventory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public class InventoryPersistenceImpl implements InventoryPersistence {

    @Autowired
    private InventoryRepository inventoryRepository;

    @Override
    public Page<Inventory> findAll(Pageable pageable) {
        return inventoryRepository.findAll(pageable);
    }

    @Override
    public List<Inventory> findAllList() {
        return inventoryRepository.findAll();
    }

    @Override
    public Optional<Inventory> findById(Long id) {
        return inventoryRepository.findById(id);
    }

    @Override
    public List<Inventory> findByLocationId(Long locationId) {
        return inventoryRepository.findByLocationId(locationId);
    }

    @Override
    public Optional<Inventory> findByLocationIdAndProductId(Long locationId, Long productId) {
        return inventoryRepository.findByLocationIdAndProductId(locationId, productId);
    }

    @Override
    public Inventory save(Inventory inventory) {
        return inventoryRepository.save(inventory);
    }

    @Override
    public void delete(Long id) {
        inventoryRepository.deleteById(id);
    }
}
