package io.github.mukesh.deliverymanagement.inventory.persistence;

import io.github.mukesh.deliverymanagement.inventory.models.InventoryTransaction;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class InventoryTransactionPersistenceImplTest {

    @Mock private InventoryTransactionRepository inventoryTransactionRepository;
    @InjectMocks private InventoryTransactionPersistenceImpl impl;

    @Test
    void findByInventoryId_delegatesToRepository() {
        InventoryTransaction tx = mock(InventoryTransaction.class);
        when(inventoryTransactionRepository.findByInventoryIdOrderByTxDateDesc(1L)).thenReturn(List.of(tx));
        assertThat(impl.findByInventoryId(1L)).containsExactly(tx);
    }

    @Test
    void findByInventoryIdAndDate_delegatesToRepository() {
        LocalDate date = LocalDate.now();
        InventoryTransaction tx = mock(InventoryTransaction.class);
        when(inventoryTransactionRepository.findByInventoryIdAndTxDateOrderByCreatedAtDesc(1L, date))
                .thenReturn(List.of(tx));
        assertThat(impl.findByInventoryIdAndDate(1L, date)).containsExactly(tx);
    }

    @Test
    void save_delegatesToRepository() {
        InventoryTransaction tx = mock(InventoryTransaction.class);
        when(inventoryTransactionRepository.save(tx)).thenReturn(tx);
        assertThat(impl.save(tx)).isEqualTo(tx);
    }
}
