package io.github.mukesh.deliverymanagement.module.order;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import io.github.mukesh.deliverymanagement.common.entity.BaseEntity;
import io.github.mukesh.deliverymanagement.module.driver.Driver;
import io.github.mukesh.deliverymanagement.module.vehicle.Vehicle;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "orders")
public class Order extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "driver_id", nullable = false)
    private Driver driver;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "vehicle_id", nullable = false)
    private Vehicle vehicle;

    @Column(name = "destination_name", nullable = false)
    private String destinationName;

    @Enumerated(EnumType.STRING)
    @Column(name = "destination_type", nullable = false)
    private DestinationType destinationType;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private OrderStatus status;

    @Column(name = "failure_reason")
    private String failureReason;

    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    private List<OrderItem> items = new ArrayList<>();

    protected Order() {}

    @JsonCreator
    public Order(
            @JsonProperty("destinationName") String destinationName,
            @JsonProperty("destinationType") DestinationType destinationType,
            @JsonProperty("items") List<OrderItem> items) {
        this.destinationName = destinationName;
        this.destinationType = destinationType;
        this.status = OrderStatus.PENDING;
        if (items != null) {
            this.items = new ArrayList<>(items);
            this.items.forEach(item -> item.assignToOrder(this));
        }
    }

    public void assignTo(Driver driver, Vehicle vehicle) {
        this.driver = driver;
        this.vehicle = vehicle;
    }

    public void complete() {
        this.status = OrderStatus.COMPLETED;
    }

    public void fail(String reason) {
        this.status = OrderStatus.FAILED;
        this.failureReason = reason;
    }

    public Driver getDriver() { return driver; }
    public Vehicle getVehicle() { return vehicle; }
    public String getDestinationName() { return destinationName; }
    public DestinationType getDestinationType() { return destinationType; }
    public OrderStatus getStatus() { return status; }
    public String getFailureReason() { return failureReason; }
    public List<OrderItem> getItems() { return items; }
}
