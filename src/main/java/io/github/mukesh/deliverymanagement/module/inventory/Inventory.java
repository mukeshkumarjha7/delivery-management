package io.github.mukesh.deliverymanagement.module.inventory;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import io.github.mukesh.deliverymanagement.common.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;

import java.math.BigDecimal;

@Entity
@Table(name = "inventory")
public class Inventory extends BaseEntity {

    @Column(name = "location_name", nullable = false)
    private String locationName;

    @Enumerated(EnumType.STRING)
    @Column(name = "location_type", nullable = false)
    private LocationType locationType;

    @Column(name = "product_name", nullable = false)
    private String productName;

    @Column(name = "quantity_gallons", nullable = false, precision = 14, scale = 2)
    private BigDecimal quantityGallons;

    protected Inventory() {}

    @JsonCreator
    public Inventory(
            @JsonProperty("locationName") String locationName,
            @JsonProperty("locationType") LocationType locationType,
            @JsonProperty("productName") String productName,
            @JsonProperty("quantityGallons") BigDecimal quantityGallons) {
        this.locationName = locationName;
        this.locationType = locationType;
        this.productName = productName;
        this.quantityGallons = quantityGallons;
    }

    public void restock(BigDecimal amount) {
        this.quantityGallons = this.quantityGallons.add(amount);
    }

    public void consume(BigDecimal amount) {
        this.quantityGallons = this.quantityGallons.subtract(amount);
    }

    public String getLocationName() { return locationName; }
    public LocationType getLocationType() { return locationType; }
    public String getProductName() { return productName; }
    public BigDecimal getQuantityGallons() { return quantityGallons; }
}
