package io.github.mukesh.deliverymanagement.inventory.service;

import io.github.mukesh.deliverymanagement.common.exception.ResourceNotFoundException;
import io.github.mukesh.deliverymanagement.inventory.dto.InventoryBatchCreateDto;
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

    /**
     * Creates or restocks inventory for multiple products at one location in a single transaction.
     * Existing entry → quantity is added (restock). Missing entry → new record created.
     */
    @Transactional
    public List<Inventory> batchCreate(InventoryBatchCreateDto dto) {
        if (dto.items() == null || dto.items().isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "items must not be empty");
        }
        Location location = locationService.findById(dto.locationId());

        return dto.items().stream().map(item -> {
            if (item.quantityGallons().compareTo(BigDecimal.ZERO) < 0) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Quantity cannot be negative for product " + item.productName());
            }
            Product product = productService.findOrCreateByName(item.productName());
            return inventoryPersistence.findByLocationIdAndProductId(location.getId(), product.getId())
                    .map(existing -> {
                        existing.restock(item.quantityGallons());
                        Inventory saved = inventoryPersistence.save(existing);
                        inventoryTransactionPersistence.save(new InventoryTransaction(
                                saved, InventoryTransactionType.RESTOCK,
                                item.quantityGallons(), LocalDate.now(), "batch create"));
                        return saved;
                    })
                    .orElseGet(() -> inventoryPersistence.save(
                            new Inventory(location, product, item.quantityGallons())));
        }).toList();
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

    /**
     * Adds {@code amount} back to the inventory record and records a RESTOCK transaction.
     * Called automatically when an allocation is returned (cargo not loaded / order failed).
     *
     * @throws ResponseStatusException 400 if {@code amount} ≤ 0
     */
    @Transactional
    public Inventory restock(Long id, BigDecimal amount) {
        return restock(id, amount, null);
    }

    /**
     * Adds {@code amount} back to the inventory record, records a RESTOCK transaction,
     * and attaches an optional audit note.
     *
     * @throws ResponseStatusException 400 if {@code amount} ≤ 0
     */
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

    /**
     * Atomically deducts {@code amount} from available inventory and records a DISPATCH transaction.
     * Called from {@link io.github.mukesh.deliverymanagement.allocation.service.AllocationService#create}
     * to reserve product stock when an allocation is created for a shift.
     *
     * @throws ResponseStatusException 400 if {@code amount} ≤ 0
     * @throws ResponseStatusException 409 CONFLICT if current quantity is less than {@code amount}
     */
    @Transactional
    public Inventory consume(Long id, BigDecimal amount) {
        return consume(id, amount, null);
    }

    /**
     * Atomically deducts {@code amount} from available inventory, records a DISPATCH transaction,
     * and attaches an optional audit note.  The operation is rejected if stock is insufficient,
     * ensuring inventory never goes negative.
     *
     * @throws ResponseStatusException 400 if {@code amount} ≤ 0
     * @throws ResponseStatusException 409 CONFLICT if current quantity is less than {@code amount}
     */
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
