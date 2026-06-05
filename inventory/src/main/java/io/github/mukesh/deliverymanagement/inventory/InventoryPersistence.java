package io.github.mukesh.deliverymanagement.inventory;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Optional;

public interface InventoryPersistence {

    Page<Inventory> findAll(Pageable pageable);

    List<Inventory> findAllList();

    Optional<Inventory> findById(Long id);

    List<Inventory> findByLocationId(Long locationId);

    Inventory save(Inventory inventory);
}
