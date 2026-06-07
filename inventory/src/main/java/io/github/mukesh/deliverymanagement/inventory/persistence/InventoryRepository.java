package io.github.mukesh.deliverymanagement.inventory.persistence;

import io.github.mukesh.deliverymanagement.inventory.models.Inventory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface InventoryRepository extends JpaRepository<Inventory, Long> {

    List<Inventory> findByLocationId(Long locationId);

    Optional<Inventory> findByLocationIdAndProductId(Long locationId, Long productId);
}
