package io.github.mukesh.deliverymanagement.inventory.models;

import io.github.mukesh.deliverymanagement.common.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "inventory_transaction")
public class InventoryTransaction extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "inventory_id", nullable = false)
    private Inventory inventory;

    @Enumerated(EnumType.STRING)
    @Column(name = "type", nullable = false)
    private InventoryTransactionType type;

    @Column(name = "quantity", nullable = false)
    private BigDecimal quantity;

    @Column(name = "tx_date", nullable = false)
    private LocalDate txDate;

    @Column(name = "note")
    private String note;

    protected InventoryTransaction() {}

    public InventoryTransaction(Inventory inventory, InventoryTransactionType type,
                                BigDecimal quantity, LocalDate txDate, String note) {
        this.inventory = inventory;
        this.type = type;
        this.quantity = quantity;
        this.txDate = txDate;
        this.note = note;
    }

    public Inventory getInventory() { return inventory; }
    public InventoryTransactionType getType() { return type; }
    public BigDecimal getQuantity() { return quantity; }
    public LocalDate getTxDate() { return txDate; }
    public String getNote() { return note; }
}
