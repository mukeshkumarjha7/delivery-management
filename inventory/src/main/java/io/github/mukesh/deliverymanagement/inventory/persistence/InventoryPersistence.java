package io.github.mukesh.deliverymanagement.inventory.persistence;

import io.github.mukesh.deliverymanagement.inventory.models.Inventory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Optional;

public interface InventoryPersistence {

    Page<Inventory> findAll(Pageable pageable);

    List<Inventory> findAllList();

    Optional<Inventory> findById(Long id);

    List<Inventory> findByLocationId(Long locationId);

    Optional<Inventory> findByLocationIdAndProductId(Long locationId, Long productId);

    Inventory save(Inventory inventory);

    void delete(Long id);
}
