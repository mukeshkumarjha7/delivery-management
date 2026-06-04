package io.github.mukesh.deliverymanagement.module.allocation;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import io.github.mukesh.deliverymanagement.common.entity.BaseEntity;
import io.github.mukesh.deliverymanagement.module.inventory.Inventory;
import io.github.mukesh.deliverymanagement.module.shift.Shift;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.math.BigDecimal;

@Entity
@Table(name = "allocations")
public class Allocation extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "shift_id", nullable = false)
    private Shift shift;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "inventory_id", nullable = false)
    private Inventory inventory;

    @Column(name = "product_name", nullable = false)
    private String productName;

    @Column(name = "allocated_quantity", nullable = false, precision = 14, scale = 2)
    private BigDecimal allocatedQuantity;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private AllocationStatus status;

    protected Allocation() {}

    @JsonCreator
    public Allocation(@JsonProperty("allocatedQuantity") BigDecimal allocatedQuantity) {
        this.allocatedQuantity = allocatedQuantity;
        this.status = AllocationStatus.PENDING;
    }

    public void assignTo(Shift shift, Inventory inventory) {
        this.shift = shift;
        this.inventory = inventory;
        this.productName = inventory.getProductName();
    }

    public void markLoaded() {
        this.status = AllocationStatus.LOADED;
    }

    public void markReturned() {
        this.status = AllocationStatus.RETURNED;
    }

    public Shift getShift() { return shift; }
    public Inventory getInventory() { return inventory; }
    public String getProductName() { return productName; }
    public BigDecimal getAllocatedQuantity() { return allocatedQuantity; }
    public AllocationStatus getStatus() { return status; }
}
