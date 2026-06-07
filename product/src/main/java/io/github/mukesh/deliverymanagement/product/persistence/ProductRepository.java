package io.github.mukesh.deliverymanagement.product.persistence;

import io.github.mukesh.deliverymanagement.product.models.Product;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProductRepository extends JpaRepository<Product, Long> {

    boolean existsByName(String name);

    java.util.Optional<Product> findByName(String name);
}
