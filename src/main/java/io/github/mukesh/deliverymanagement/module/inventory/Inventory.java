package io.github.mukesh.deliverymanagement.module.inventory;

import io.github.mukesh.deliverymanagement.common.entity.BaseEntity;
import io.github.mukesh.deliverymanagement.module.location.Location;
import io.github.mukesh.deliverymanagement.module.product.Product;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.math.BigDecimal;

@Entity
@Table(name = "inventory")
public class Inventory extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "location_id", nullable = false)
    private Location location;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    @Column(name = "quantity_gallons", nullable = false)
    private BigDecimal quantityGallons;

    protected Inventory() {}

    public Inventory(Location location, Product product, BigDecimal quantityGallons) {
        this.location = location;
        this.product = product;
        this.quantityGallons = quantityGallons;
    }

    public void restock(BigDecimal amount) {
        this.quantityGallons = this.quantityGallons.add(amount);
    }

    public void consume(BigDecimal amount) {
        this.quantityGallons = this.quantityGallons.subtract(amount);
    }

    public Location getLocation() { return location; }
    public Product getProduct() { return product; }
    public BigDecimal getQuantityGallons() { return quantityGallons; }
}
