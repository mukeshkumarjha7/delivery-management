package io.github.mukesh.deliverymanagement.product.service;

import io.github.mukesh.deliverymanagement.common.exception.ResourceNotFoundException;
import io.github.mukesh.deliverymanagement.product.models.Product;
import io.github.mukesh.deliverymanagement.product.persistence.ProductPersistence;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProductServiceTest {

    @Mock
    private ProductPersistence productPersistence;

    @InjectMocks
    private ProductService productService;

    private Product makeProduct(Long id, String name) {
        Product p = new Product(name, "desc");
        ReflectionTestUtils.setField(p, "id", id);
        return p;
    }

    @Test
    void findAll_returnsPaged() {
        Pageable pageable = PageRequest.of(0, 10);
        Page<Product> page = new PageImpl<>(List.of(makeProduct(1L, "Diesel")));
        when(productPersistence.findAll(pageable)).thenReturn(page);

        assertThat(productService.findAll(pageable).getTotalElements()).isEqualTo(1);
    }

    @Test
    void findById_found() {
        Product p = makeProduct(1L, "Diesel");
        when(productPersistence.findById(1L)).thenReturn(Optional.of(p));

        assertThat(productService.findById(1L).getName()).isEqualTo("Diesel");
    }

    @Test
    void findById_notFound_throwsResourceNotFoundException() {
        when(productPersistence.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> productService.findById(99L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void create_success() {
        Product p = new Product("Petrol", "regular petrol");
        when(productPersistence.existsByName("Petrol")).thenReturn(false);
        when(productPersistence.save(p)).thenReturn(p);

        assertThat(productService.create(p).getName()).isEqualTo("Petrol");
    }

    @Test
    void create_duplicateName_throws409() {
        Product p = new Product("Diesel", "desc");
        when(productPersistence.existsByName("Diesel")).thenReturn(true);

        assertThatThrownBy(() -> productService.create(p))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("already exists");

        verify(productPersistence, never()).save(any());
    }

    @Test
    void update_success() {
        Product existing = makeProduct(1L, "Old");
        Product updated = new Product("New", "updated desc");
        when(productPersistence.findById(1L)).thenReturn(Optional.of(existing));
        when(productPersistence.save(existing)).thenReturn(existing);

        Product result = productService.update(1L, updated);

        assertThat(result.getName()).isEqualTo("New");
    }

    @Test
    void update_notFound_throwsResourceNotFoundException() {
        when(productPersistence.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> productService.update(99L, new Product("X", "")))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void delete_success() {
        when(productPersistence.findById(1L)).thenReturn(Optional.of(makeProduct(1L, "Diesel")));

        productService.delete(1L);

        verify(productPersistence).delete(1L);
    }

    @Test
    void delete_notFound_throwsResourceNotFoundException() {
        when(productPersistence.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> productService.delete(99L))
                .isInstanceOf(ResourceNotFoundException.class);

        verify(productPersistence, never()).delete(any());
    }
}
