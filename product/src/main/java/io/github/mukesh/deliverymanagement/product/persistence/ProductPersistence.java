package io.github.mukesh.deliverymanagement.product.persistence;

import io.github.mukesh.deliverymanagement.product.models.Product;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.Optional;

import java.util.Optional;

public interface ProductPersistence {

    Page<Product> findAll(Pageable pageable);

    Optional<Product> findById(Long id);

    boolean existsByName(String name);

    Optional<Product> findByName(String name);

    Product save(Product product);

    void delete(Long id);
}
