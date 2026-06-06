package io.github.mukesh.deliverymanagement.product.persistence;

import io.github.mukesh.deliverymanagement.product.models.Product;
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
class ProductPersistenceImplTest {

    @Mock private ProductRepository productRepository;
    @InjectMocks private ProductPersistenceImpl impl;

    @Test
    void findAll_delegatesToRepository() {
        var page = new PageImpl<>(List.of(new Product("Diesel", "fuel")));
        when(productRepository.findAll(PageRequest.of(0, 10))).thenReturn(page);
        assertThat(impl.findAll(PageRequest.of(0, 10))).isEqualTo(page);
    }

    @Test
    void findById_delegatesToRepository() {
        Product p = new Product("Diesel", "fuel");
        when(productRepository.findById(1L)).thenReturn(Optional.of(p));
        assertThat(impl.findById(1L)).contains(p);
    }

    @Test
    void findById_notFound_returnsEmpty() {
        when(productRepository.findById(99L)).thenReturn(Optional.empty());
        assertThat(impl.findById(99L)).isEmpty();
    }

    @Test
    void existsByName_delegatesToRepository() {
        when(productRepository.existsByName("Diesel")).thenReturn(true);
        assertThat(impl.existsByName("Diesel")).isTrue();
    }

    @Test
    void save_delegatesToRepository() {
        Product p = new Product("Diesel", "fuel");
        when(productRepository.save(p)).thenReturn(p);
        assertThat(impl.save(p)).isEqualTo(p);
    }

    @Test
    void delete_delegatesToRepository() {
        impl.delete(1L);
        verify(productRepository).deleteById(1L);
    }
}
