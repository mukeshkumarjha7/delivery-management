package io.github.mukesh.deliverymanagement.module.inventory;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface InventoryRepository extends JpaRepository<Inventory, Long> {

    List<Inventory> findByLocationName(String locationName);
}
