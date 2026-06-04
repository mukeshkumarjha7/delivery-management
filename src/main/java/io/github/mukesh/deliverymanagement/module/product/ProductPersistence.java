package io.github.mukesh.deliverymanagement.module.product;

import java.util.List;
import java.util.Optional;

public interface ProductPersistence {

    List<Product> findAll();

    Optional<Product> findById(Long id);

    boolean existsByName(String name);

    Product save(Product product);
}
