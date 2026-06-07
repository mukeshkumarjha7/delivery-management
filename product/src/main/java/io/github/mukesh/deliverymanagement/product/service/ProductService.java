package io.github.mukesh.deliverymanagement.product.service;

import io.github.mukesh.deliverymanagement.common.exception.ResourceNotFoundException;
import io.github.mukesh.deliverymanagement.product.models.Product;
import io.github.mukesh.deliverymanagement.product.persistence.ProductPersistence;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class ProductService {

    @Autowired
    private ProductPersistence productPersistence;

    @Transactional(readOnly = true)
    public Page<Product> findAll(Pageable pageable) {
        return productPersistence.findAll(pageable);
    }

    @Transactional(readOnly = true)
    public Product findById(Long id) {
        return productPersistence.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product", id));
    }

    /** Returns the product with the given name, creating it (with description = name) if absent. */
    @Transactional
    public Product findOrCreateByName(String name) {
        return productPersistence.findByName(name)
                .orElseGet(() -> productPersistence.save(new Product(name, name)));
    }

    @Transactional
    public Product create(Product product) {
        if (productPersistence.existsByName(product.getName())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Product '" + product.getName() + "' already exists");
        }
        return productPersistence.save(product);
    }

    @Transactional
    public Product update(Long id, Product updated) {
        Product existing = findById(id);
        existing.update(updated.getName(), updated.getDescription());
        return productPersistence.save(existing);
    }

    @Transactional
    public void delete(Long id) {
        findById(id);
        productPersistence.delete(id);
    }
}
