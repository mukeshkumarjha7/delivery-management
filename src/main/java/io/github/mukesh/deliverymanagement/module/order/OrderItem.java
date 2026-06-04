package io.github.mukesh.deliverymanagement.module.order;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import io.github.mukesh.deliverymanagement.common.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.math.BigDecimal;

@Entity
@Table(name = "order_items")
public class OrderItem extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "order_id", nullable = false)
    @JsonIgnore
    private Order order;

    @Column(name = "product_name", nullable = false)
    private String productName;

    @Column(name = "assigned_quantity", nullable = false)
    private BigDecimal assignedQuantity;

    @Column(name = "delivered_quantity")
    private BigDecimal deliveredQuantity;

    protected OrderItem() {}

    @JsonCreator
    public OrderItem(
            @JsonProperty("productName") String productName,
            @JsonProperty("assignedQuantity") BigDecimal assignedQuantity) {
        this.productName = productName;
        this.assignedQuantity = assignedQuantity;
    }

    // called by Order to set back-reference
    void assignToOrder(Order order) {
        this.order = order;
    }

    public void markDelivered(BigDecimal deliveredQuantity) {
        this.deliveredQuantity = deliveredQuantity;
    }

    public String getProductName() { return productName; }
    public BigDecimal getAssignedQuantity() { return assignedQuantity; }
    public BigDecimal getDeliveredQuantity() { return deliveredQuantity; }
}
