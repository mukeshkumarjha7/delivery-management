package io.github.mukesh.deliverymanagement.module.inventory;

import io.github.mukesh.deliverymanagement.common.exception.ResourceNotFoundException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.List;

@Service
public class InventoryService {

    @Autowired
    private InventoryPersistence inventoryPersistence;

    @Transactional(readOnly = true)
    public List<Inventory> findAll() {
        return inventoryPersistence.findAll();
    }

    @Transactional(readOnly = true)
    public Inventory findById(Long id) {
        return inventoryPersistence.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Inventory", id));
    }

    @Transactional(readOnly = true)
    public List<Inventory> findByLocationName(String locationName) {
        return inventoryPersistence.findByLocationName(locationName);
    }

    @Transactional
    public Inventory create(Inventory inventory) {
        if (inventory.getQuantityGallons().compareTo(BigDecimal.ZERO) < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Initial quantity cannot be negative");
        }
        return inventoryPersistence.save(inventory);
    }

    @Transactional
    public Inventory restock(Long id, BigDecimal amount) {
        Inventory inventory = findById(id);
        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Restock amount must be positive");
        }
        inventory.restock(amount);
        return inventoryPersistence.save(inventory);
    }

    @Transactional
    public Inventory consume(Long id, BigDecimal amount) {
        Inventory inventory = findById(id);
        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Consume amount must be positive");
        }
        if (inventory.getQuantityGallons().compareTo(amount) < 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Insufficient inventory");
        }
        inventory.consume(amount);
        return inventoryPersistence.save(inventory);
    }
}
