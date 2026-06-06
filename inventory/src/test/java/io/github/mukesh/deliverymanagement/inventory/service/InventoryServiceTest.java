package io.github.mukesh.deliverymanagement.inventory.service;

import io.github.mukesh.deliverymanagement.common.exception.ResourceNotFoundException;
import io.github.mukesh.deliverymanagement.inventory.dto.InventoryTransactionDto;
import io.github.mukesh.deliverymanagement.inventory.models.Inventory;
import io.github.mukesh.deliverymanagement.inventory.models.InventoryTransaction;
import io.github.mukesh.deliverymanagement.inventory.models.InventoryTransactionType;
import io.github.mukesh.deliverymanagement.inventory.persistence.InventoryPersistence;
import io.github.mukesh.deliverymanagement.inventory.persistence.InventoryTransactionPersistence;
import io.github.mukesh.deliverymanagement.location.models.Location;
import io.github.mukesh.deliverymanagement.location.models.LocationType;
import io.github.mukesh.deliverymanagement.location.service.LocationService;
import io.github.mukesh.deliverymanagement.product.models.Product;
import io.github.mukesh.deliverymanagement.product.service.ProductService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class InventoryServiceTest {

    @Mock private InventoryPersistence inventoryPersistence;
    @Mock private InventoryTransactionPersistence inventoryTransactionPersistence;
    @Mock private LocationService locationService;
    @Mock private ProductService productService;

    @InjectMocks
    private InventoryService inventoryService;

    private Location makeLocation(Long id) {
        Location loc = new Location("Hub A", "Addr", LocationType.HUB,
                new BigDecimal("25.000000"), new BigDecimal("55.000000"));
        ReflectionTestUtils.setField(loc, "id", id);
        return loc;
    }

    private Product makeProduct(Long id) {
        Product p = new Product("Diesel", "fuel");
        ReflectionTestUtils.setField(p, "id", id);
        return p;
    }

    private Inventory makeInventory(Long id, BigDecimal qty) {
        Inventory inv = new Inventory(makeLocation(1L), makeProduct(1L), qty);
        ReflectionTestUtils.setField(inv, "id", id);
        return inv;
    }

    // ─── findAll ──────────────────────────────────────────────────────────────

    @Test
    void findAll_returnsPaged() {
        when(inventoryPersistence.findAll(PageRequest.of(0, 10)))
                .thenReturn(new PageImpl<>(List.of()));
        assertThat(inventoryService.findAll(PageRequest.of(0, 10))).isNotNull();
    }

    // ─── findById ─────────────────────────────────────────────────────────────

    @Test
    void findById_found() {
        Inventory inv = makeInventory(1L, new BigDecimal("100.00"));
        when(inventoryPersistence.findById(1L)).thenReturn(Optional.of(inv));

        assertThat(inventoryService.findById(1L).getQuantityGallons())
                .isEqualByComparingTo("100.00");
    }

    @Test
    void findById_notFound_throwsResourceNotFoundException() {
        when(inventoryPersistence.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> inventoryService.findById(99L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    // ─── findByLocationId ─────────────────────────────────────────────────────

    @Test
    void findByLocationId_returnsList() {
        Inventory inv = makeInventory(1L, new BigDecimal("50.00"));
        when(inventoryPersistence.findByLocationId(1L)).thenReturn(List.of(inv));

        assertThat(inventoryService.findByLocationId(1L)).hasSize(1);
    }

    // ─── getSummary ───────────────────────────────────────────────────────────

    @Test
    void getSummary_groupsByLocation() {
        Location loc = makeLocation(1L);
        Product product = makeProduct(1L);
        Inventory inv1 = new Inventory(loc, product, new BigDecimal("100.00"));
        Inventory inv2 = new Inventory(loc, product, new BigDecimal("50.00"));
        when(inventoryPersistence.findAllList()).thenReturn(List.of(inv1, inv2));

        var summary = inventoryService.getSummary();

        assertThat(summary).hasSize(1);
        assertThat(summary.get(0).locationName()).isEqualTo("Hub A");
    }

    // ─── create ───────────────────────────────────────────────────────────────

    @Test
    void create_success() {
        Location loc = makeLocation(1L);
        Product product = makeProduct(1L);
        Inventory inv = new Inventory(loc, product, new BigDecimal("200.00"));
        when(locationService.findById(1L)).thenReturn(loc);
        when(productService.findById(1L)).thenReturn(product);
        when(inventoryPersistence.save(any())).thenReturn(inv);

        Inventory result = inventoryService.create(1L, 1L, new BigDecimal("200.00"));

        assertThat(result.getQuantityGallons()).isEqualByComparingTo("200.00");
    }

    @Test
    void create_negativeQuantity_throws400() {
        assertThatThrownBy(() -> inventoryService.create(1L, 1L, new BigDecimal("-1.00")))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("negative");
    }

    // ─── restock ──────────────────────────────────────────────────────────────

    @Test
    void restock_success() {
        Inventory inv = makeInventory(1L, new BigDecimal("100.00"));
        when(inventoryPersistence.findById(1L)).thenReturn(Optional.of(inv));
        when(inventoryPersistence.save(inv)).thenReturn(inv);
        when(inventoryTransactionPersistence.save(any())).thenReturn(null);

        Inventory result = inventoryService.restock(1L, new BigDecimal("50.00"));

        assertThat(result.getQuantityGallons()).isEqualByComparingTo("150.00");
        verify(inventoryTransactionPersistence).save(any(InventoryTransaction.class));
    }

    @Test
    void restock_withNote_savesTransaction() {
        Inventory inv = makeInventory(1L, new BigDecimal("100.00"));
        when(inventoryPersistence.findById(1L)).thenReturn(Optional.of(inv));
        when(inventoryPersistence.save(inv)).thenReturn(inv);
        when(inventoryTransactionPersistence.save(any())).thenReturn(null);

        inventoryService.restock(1L, new BigDecimal("25.00"), "manual restock");

        verify(inventoryTransactionPersistence).save(any());
    }

    @Test
    void restock_zeroAmount_throws400() {
        assertThatThrownBy(() -> inventoryService.restock(1L, BigDecimal.ZERO))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("positive");
    }

    @Test
    void restock_negativeAmount_throws400() {
        assertThatThrownBy(() -> inventoryService.restock(1L, new BigDecimal("-10.00")))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("positive");
    }

    // ─── consume ──────────────────────────────────────────────────────────────

    @Test
    void consume_success() {
        Inventory inv = makeInventory(1L, new BigDecimal("100.00"));
        when(inventoryPersistence.findById(1L)).thenReturn(Optional.of(inv));
        when(inventoryPersistence.save(inv)).thenReturn(inv);
        when(inventoryTransactionPersistence.save(any())).thenReturn(null);

        Inventory result = inventoryService.consume(1L, new BigDecimal("30.00"));

        assertThat(result.getQuantityGallons()).isEqualByComparingTo("70.00");
    }

    @Test
    void consume_insufficientInventory_throwsConflict() {
        Inventory inv = makeInventory(1L, new BigDecimal("10.00"));
        when(inventoryPersistence.findById(1L)).thenReturn(Optional.of(inv));

        assertThatThrownBy(() -> inventoryService.consume(1L, new BigDecimal("50.00")))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("Insufficient");
    }

    @Test
    void consume_zeroAmount_throws400() {
        assertThatThrownBy(() -> inventoryService.consume(1L, BigDecimal.ZERO))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("positive");
    }

    // ─── getTransactions ──────────────────────────────────────────────────────

    @Test
    void getTransactions_noDateFilter_returnsAll() {
        Inventory inv = makeInventory(1L, new BigDecimal("100.00"));
        when(inventoryPersistence.findById(1L)).thenReturn(Optional.of(inv));
        when(inventoryTransactionPersistence.findByInventoryId(1L)).thenReturn(List.of());

        List<InventoryTransactionDto> result = inventoryService.getTransactions(1L, null);

        assertThat(result).isEmpty();
    }

    @Test
    void getTransactions_withDateFilter_callsDateQuery() {
        Inventory inv = makeInventory(1L, new BigDecimal("100.00"));
        LocalDate date = LocalDate.of(2026, 6, 1);
        when(inventoryPersistence.findById(1L)).thenReturn(Optional.of(inv));
        when(inventoryTransactionPersistence.findByInventoryIdAndDate(1L, date))
                .thenReturn(List.of());

        inventoryService.getTransactions(1L, date);

        verify(inventoryTransactionPersistence).findByInventoryIdAndDate(1L, date);
        verify(inventoryTransactionPersistence, never()).findByInventoryId(any());
    }

    // ─── delete ───────────────────────────────────────────────────────────────

    @Test
    void delete_success() {
        when(inventoryPersistence.findById(1L)).thenReturn(Optional.of(makeInventory(1L, BigDecimal.TEN)));

        inventoryService.delete(1L);

        verify(inventoryPersistence).delete(1L);
    }

    @Test
    void delete_notFound_throwsResourceNotFoundException() {
        when(inventoryPersistence.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> inventoryService.delete(99L))
                .isInstanceOf(ResourceNotFoundException.class);
    }
}
