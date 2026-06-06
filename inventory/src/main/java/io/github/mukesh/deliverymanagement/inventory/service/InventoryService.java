package io.github.mukesh.deliverymanagement.inventory.service;

import io.github.mukesh.deliverymanagement.common.exception.ResourceNotFoundException;
import io.github.mukesh.deliverymanagement.inventory.dto.InventoryTransactionDto;
import io.github.mukesh.deliverymanagement.inventory.dto.LocationInventorySummaryDto;
import io.github.mukesh.deliverymanagement.inventory.models.Inventory;
import io.github.mukesh.deliverymanagement.inventory.models.InventoryTransaction;
import io.github.mukesh.deliverymanagement.inventory.models.InventoryTransactionType;
import io.github.mukesh.deliverymanagement.inventory.persistence.InventoryPersistence;
import io.github.mukesh.deliverymanagement.inventory.persistence.InventoryTransactionPersistence;
import io.github.mukesh.deliverymanagement.location.models.Location;
import io.github.mukesh.deliverymanagement.location.service.LocationService;
import io.github.mukesh.deliverymanagement.product.models.Product;
import io.github.mukesh.deliverymanagement.product.service.ProductService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class InventoryService {

    @Autowired
    private InventoryPersistence inventoryPersistence;

    @Autowired
    private InventoryTransactionPersistence inventoryTransactionPersistence;

    @Autowired
    private LocationService locationService;

    @Autowired
    private ProductService productService;

    @Transactional(readOnly = true)
    public Page<Inventory> findAll(Pageable pageable) {
        return inventoryPersistence.findAll(pageable);
    }

    @Transactional(readOnly = true)
    public List<LocationInventorySummaryDto> getSummary() {
        return inventoryPersistence.findAllList().stream()
                .collect(Collectors.groupingBy(Inventory::getLocation))
                .entrySet().stream()
                .map(e -> LocationInventorySummaryDto.from(e.getKey(), e.getValue()))
                .sorted(Comparator.comparing(LocationInventorySummaryDto::locationName))
                .toList();
    }

    @Transactional(readOnly = true)
    public Inventory findById(Long id) {
        return inventoryPersistence.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Inventory", id));
    }

    @Transactional(readOnly = true)
    public List<Inventory> findByLocationId(Long locationId) {
        return inventoryPersistence.findByLocationId(locationId);
    }

    @Transactional
    public Inventory create(Long locationId, Long productId, BigDecimal quantityGallons) {
        if (quantityGallons.compareTo(BigDecimal.ZERO) < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Initial quantity cannot be negative");
        }
        Location location = locationService.findById(locationId);
        Product product = productService.findById(productId);
        return inventoryPersistence.save(new Inventory(location, product, quantityGallons));
    }

    @Transactional
    public Inventory restock(Long id, BigDecimal amount) {
        return restock(id, amount, null);
    }

    @Transactional
    public Inventory restock(Long id, BigDecimal amount, String note) {
        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Restock amount must be positive");
        }
        Inventory inventory = findById(id);
        inventory.restock(amount);
        Inventory saved = inventoryPersistence.save(inventory);
        inventoryTransactionPersistence.save(new InventoryTransaction(
                saved, InventoryTransactionType.RESTOCK, amount, LocalDate.now(), note));
        return saved;
    }

    @Transactional
    public Inventory consume(Long id, BigDecimal amount) {
        return consume(id, amount, null);
    }

    @Transactional
    public Inventory consume(Long id, BigDecimal amount, String note) {
        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Consume amount must be positive");
        }
        Inventory inventory = findById(id);
        if (inventory.getQuantityGallons().compareTo(amount) < 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Insufficient inventory");
        }
        inventory.consume(amount);
        Inventory saved = inventoryPersistence.save(inventory);
        inventoryTransactionPersistence.save(new InventoryTransaction(
                saved, InventoryTransactionType.DISPATCH, amount, LocalDate.now(), note));
        return saved;
    }

    @Transactional(readOnly = true)
    public List<InventoryTransactionDto> getTransactions(Long inventoryId, LocalDate date) {
        findById(inventoryId);
        List<InventoryTransaction> txns = date != null
                ? inventoryTransactionPersistence.findByInventoryIdAndDate(inventoryId, date)
                : inventoryTransactionPersistence.findByInventoryId(inventoryId);
        return txns.stream().map(InventoryTransactionDto::from).toList();
    }

    @Transactional
    public void delete(Long id) {
        findById(id);
        inventoryPersistence.delete(id);
    }
}
