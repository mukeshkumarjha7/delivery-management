package io.github.mukesh.deliverymanagement.vehicle.models;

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
@Table(name = "vehicles")
public class Vehicle extends BaseEntity {

    @Column(name = "plate_number", nullable = false, unique = true)
    private String plateNumber;

    private String model;

    @Column(name = "capacity")
    private BigDecimal capacity;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private VehicleStatus status;

    protected Vehicle() {}

    @JsonCreator
    public Vehicle(
            @JsonProperty("plateNumber") String plateNumber,
            @JsonProperty("model") String model,
            @JsonProperty("capacity") BigDecimal capacity) {
        this.plateNumber = plateNumber;
        this.model = model;
        this.capacity = capacity;
        this.status = VehicleStatus.AVAILABLE;
    }

    public void update(String model, BigDecimal capacity, VehicleStatus status) {
        this.model = model;
        this.capacity = capacity;
        this.status = status;
    }

    public String getPlateNumber() { return plateNumber; }
    public String getModel() { return model; }
    public BigDecimal getCapacity() { return capacity; }
    public VehicleStatus getStatus() { return status; }
}
