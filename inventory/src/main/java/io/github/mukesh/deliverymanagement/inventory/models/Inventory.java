package io.github.mukesh.deliverymanagement.inventory.models;

import com.fasterxml.jackson.annotation.JsonIgnore;
import io.github.mukesh.deliverymanagement.common.entity.BaseEntity;
import io.github.mukesh.deliverymanagement.location.models.Location;
import io.github.mukesh.deliverymanagement.product.models.Product;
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
    @JsonIgnore
    private Location location;

    @Column(name = "location_id", insertable = false, updatable = false)
    private Long locationId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "product_id", nullable = false)
    @JsonIgnore
    private Product product;

    @Column(name = "product_id", insertable = false, updatable = false)
    private Long productId;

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

    @JsonIgnore public Location getLocation() { return location; }
    @JsonIgnore public Product getProduct()   { return product; }
    public Long getLocationId()               { return locationId; }
    public Long getProductId()                { return productId; }
    public BigDecimal getQuantityGallons()    { return quantityGallons; }
}
