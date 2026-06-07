package io.github.mukesh.deliverymanagement.order.models;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import io.github.mukesh.deliverymanagement.common.entity.BaseEntity;
import io.github.mukesh.deliverymanagement.product.models.Product;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;

import java.math.BigDecimal;

@Entity
@Table(name = "order_items")
public class OrderItem extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "order_id", nullable = false)
    @JsonIgnore
    private Order order;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "product_id")
    private Product product;

    /**
     * Holds the productId from the incoming JSON until the service resolves it
     * to a Product entity. Not persisted.
     */
    @Transient
    private Long productId;

    @Column(name = "assigned_quantity", nullable = false)
    private BigDecimal assignedQuantity;

    @Column(name = "delivered_quantity")
    private BigDecimal deliveredQuantity;

    protected OrderItem() {}

    @JsonCreator
    public OrderItem(
            @JsonProperty("productId") Long productId,
            @JsonProperty("assignedQuantity") BigDecimal assignedQuantity) {
        this.productId = productId;
        this.assignedQuantity = assignedQuantity;
    }

    public OrderItem(Product product, BigDecimal assignedQuantity) {
        this.product = product;
        this.assignedQuantity = assignedQuantity;
    }

    void assignToOrder(Order order) {
        this.order = order;
    }

    public void assignProduct(Product product) {
        this.product = product;
        this.productId = null;
    }

    public void markDelivered(BigDecimal deliveredQuantity) {
        this.deliveredQuantity = deliveredQuantity;
    }

    public Long getProductId() { return product != null ? product.getId() : productId; }
    public Product getProduct() { return product; }
    public BigDecimal getAssignedQuantity() { return assignedQuantity; }
    public BigDecimal getDeliveredQuantity() { return deliveredQuantity; }
}
