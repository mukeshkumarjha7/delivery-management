package io.github.mukesh.deliverymanagement.module.shift;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import io.github.mukesh.deliverymanagement.common.entity.BaseEntity;
import io.github.mukesh.deliverymanagement.module.driver.Driver;
import io.github.mukesh.deliverymanagement.module.vehicle.Vehicle;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.LocalDate;

@Entity
@Table(name = "shifts")
public class Shift extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "driver_id", nullable = false)
    private Driver driver;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "vehicle_id", nullable = false)
    private Vehicle vehicle;

    @Column(name = "shift_date", nullable = false)
    private LocalDate shiftDate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ShiftStatus status;

    protected Shift() {}

    @JsonCreator
    public Shift(@JsonProperty("shiftDate") LocalDate shiftDate) {
        this.shiftDate = shiftDate;
        this.status = ShiftStatus.SCHEDULED;
    }

    public void assignTo(Driver driver, Vehicle vehicle) {
        this.driver = driver;
        this.vehicle = vehicle;
    }

    public void start() {
        this.status = ShiftStatus.ACTIVE;
    }

    public void complete() {
        this.status = ShiftStatus.COMPLETED;
    }

    public void cancel() {
        this.status = ShiftStatus.CANCELLED;
    }

    public Driver getDriver() { return driver; }
    public Vehicle getVehicle() { return vehicle; }
    public LocalDate getShiftDate() { return shiftDate; }
    public ShiftStatus getStatus() { return status; }
}
