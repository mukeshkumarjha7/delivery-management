package io.github.mukesh.deliverymanagement.order.models;

import com.fasterxml.jackson.annotation.JsonIgnore;
import io.github.mukesh.deliverymanagement.common.entity.BaseEntity;
import io.github.mukesh.deliverymanagement.location.models.Location;
import io.github.mukesh.deliverymanagement.shift.models.Shift;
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

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "orders")
public class Order extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "source_location_id")
    @JsonIgnore
    private Location sourceLocation;

    @Column(name = "source_location_id", insertable = false, updatable = false)
    private Long sourceLocationId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "location_id")
    @JsonIgnore
    private Location destinationLocation;

    @Column(name = "location_id", insertable = false, updatable = false)
    private Long destinationLocationId;

    @Column(name = "requested_date")
    private LocalDate requestedDate;

    @Column(name = "requested_start_time")
    private LocalTime requestedStartTime;

    @Column(name = "requested_end_time")
    private LocalTime requestedEndTime;

    /**
     * Set during dispatch to the primary driver's shift (first leg, first vehicle).
     * Used for ownership checks in start/complete/fail operations.
     * Null until the order is dispatched.
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "shift_id")
    @JsonIgnore
    private Shift shift;

    @Column(name = "shift_id", insertable = false, updatable = false)
    private Long shiftId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private OrderStatus status;

    @Column(name = "failure_reason")
    private String failureReason;

    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    private List<OrderItem> items = new ArrayList<>();

    protected Order() {}

    public Order(Location sourceLocation, Location destinationLocation,
                 LocalDate requestedDate, LocalTime requestedStartTime, LocalTime requestedEndTime,
                 List<OrderItem> items) {
        this.sourceLocation = sourceLocation;
        this.destinationLocation = destinationLocation;
        this.requestedDate = requestedDate;
        this.requestedStartTime = requestedStartTime;
        this.requestedEndTime = requestedEndTime;
        this.status = OrderStatus.PENDING;
        if (items != null) {
            this.items = new ArrayList<>(items);
            this.items.forEach(item -> item.assignToOrder(this));
        }
    }

    public void markDispatched(Shift primaryShift) {
        this.shift = primaryShift;
        this.status = OrderStatus.DISPATCHED;
    }

    public void start() {
        this.status = OrderStatus.IN_PROGRESS;
    }

    public void complete() {
        this.status = OrderStatus.COMPLETED;
    }

    public void fail(String reason) {
        this.status = OrderStatus.FAILED;
        this.failureReason = reason;
    }

    @JsonIgnore public Location getSourceLocation()      { return sourceLocation; }
    @JsonIgnore public Location getDestinationLocation() { return destinationLocation; }
    @JsonIgnore public Shift getShift()                  { return shift; }
    public Long getSourceLocationId()                    { return sourceLocationId; }
    public Long getDestinationLocationId()               { return destinationLocationId; }
    public Long getShiftId()                             { return shiftId; }
    public LocalDate getRequestedDate()         { return requestedDate; }
    public LocalTime getRequestedStartTime()    { return requestedStartTime; }
    public LocalTime getRequestedEndTime()      { return requestedEndTime; }
    public OrderStatus getStatus()              { return status; }
    public String getFailureReason()            { return failureReason; }
    public List<OrderItem> getItems()           { return items; }
}
