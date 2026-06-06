package io.github.mukesh.deliverymanagement.inventory.persistence;

import io.github.mukesh.deliverymanagement.inventory.models.Inventory;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class InventoryPersistenceImplTest {

    @Mock private InventoryRepository inventoryRepository;
    @InjectMocks private InventoryPersistenceImpl impl;

    @Test
    void findAll_delegatesToRepository() {
        var page = new PageImpl<>(List.<Inventory>of());
        when(inventoryRepository.findAll(PageRequest.of(0, 10))).thenReturn(page);
        assertThat(impl.findAll(PageRequest.of(0, 10))).isEqualTo(page);
    }

    @Test
    void findAllList_delegatesToRepository() {
        when(inventoryRepository.findAll()).thenReturn(List.of());
        assertThat(impl.findAllList()).isEmpty();
    }

    @Test
    void findById_delegatesToRepository() {
        Inventory inv = mock(Inventory.class);
        when(inventoryRepository.findById(1L)).thenReturn(Optional.of(inv));
        assertThat(impl.findById(1L)).contains(inv);
    }

    @Test
    void findById_notFound_returnsEmpty() {
        when(inventoryRepository.findById(99L)).thenReturn(Optional.empty());
        assertThat(impl.findById(99L)).isEmpty();
    }

    @Test
    void findByLocationId_delegatesToRepository() {
        when(inventoryRepository.findByLocationId(1L)).thenReturn(List.of());
        assertThat(impl.findByLocationId(1L)).isEmpty();
    }

    @Test
    void save_delegatesToRepository() {
        Inventory inv = mock(Inventory.class);
        when(inventoryRepository.save(inv)).thenReturn(inv);
        assertThat(impl.save(inv)).isEqualTo(inv);
    }

    @Test
    void delete_delegatesToRepository() {
        impl.delete(1L);
        verify(inventoryRepository).deleteById(1L);
    }
}
