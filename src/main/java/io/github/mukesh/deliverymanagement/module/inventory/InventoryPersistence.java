package io.github.mukesh.deliverymanagement.module.inventory;

import java.util.List;
import java.util.Optional;

public interface InventoryPersistence {

    List<Inventory> findAll();

    Optional<Inventory> findById(Long id);

    List<Inventory> findByLocationId(Long locationId);

    Inventory save(Inventory inventory);
}
