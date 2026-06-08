package io.github.mukesh.deliverymanagement.allocation.models;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import io.github.mukesh.deliverymanagement.common.entity.BaseEntity;
import io.github.mukesh.deliverymanagement.inventory.models.Inventory;
import io.github.mukesh.deliverymanagement.shift.models.Shift;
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
    @JsonIgnore
    private Shift shift;

    @Column(name = "shift_id", insertable = false, updatable = false)
    private Long shiftId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "inventory_id", nullable = false)
    @JsonIgnore
    private Inventory inventory;

    @Column(name = "inventory_id", insertable = false, updatable = false)
    private Long inventoryId;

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
    }

    public void markLoaded() {
        this.status = AllocationStatus.LOADED;
    }

    public void markReturned() {
        this.status = AllocationStatus.RETURNED;
    }

    @JsonIgnore public Shift getShift()         { return shift; }
    @JsonIgnore public Inventory getInventory() { return inventory; }
    public Long getShiftId()                    { return shiftId; }
    public Long getInventoryId()                { return inventoryId; }
    public BigDecimal getAllocatedQuantity() { return allocatedQuantity; }
    public AllocationStatus getStatus() { return status; }
}
