package io.github.mukesh.deliverymanagement.shift.models;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import io.github.mukesh.deliverymanagement.common.entity.BaseEntity;
import io.github.mukesh.deliverymanagement.driver.models.Driver;
import io.github.mukesh.deliverymanagement.vehicle.models.Vehicle;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.LocalDate;
import java.time.LocalTime;

@Entity
@Table(name = "shifts")
public class Shift extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "driver_id", nullable = false)
    private Driver driver;

    /** Nullable — vehicle is allocated separately after shift is created. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "vehicle_id")
    private Vehicle vehicle;

    @Column(name = "shift_date", nullable = false)
    private LocalDate shiftDate;

    @Column(name = "start_time", nullable = false)
    private LocalTime startTime;

    @Column(name = "end_time", nullable = false)
    private LocalTime endTime;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ShiftStatus status;

    protected Shift() {}

    @JsonCreator
    public Shift(
            @JsonProperty("shiftDate") LocalDate shiftDate,
            @JsonProperty("startTime") LocalTime startTime,
            @JsonProperty("endTime") LocalTime endTime) {
        this.shiftDate = shiftDate;
        this.startTime = startTime != null ? startTime : LocalTime.of(8, 0);
        this.endTime = endTime != null ? endTime : this.startTime.plusHours(8);
        this.status = ShiftStatus.SCHEDULED;
    }

    public void assignDriver(Driver driver) {
        this.driver = driver;
    }

    public void assignVehicle(Vehicle vehicle) {
        this.vehicle = vehicle;
    }

    /** Legacy helper used when vehicle is provided at creation time. */
    public void assignTo(Driver driver, Vehicle vehicle) {
        this.driver = driver;
        this.vehicle = vehicle;
    }

    public void start() { this.status = ShiftStatus.ACTIVE; }
    public void complete() { this.status = ShiftStatus.COMPLETED; }
    public void cancel() { this.status = ShiftStatus.CANCELLED; }

    public boolean overlapsWith(LocalDate date, LocalTime from, LocalTime to) {
        return this.shiftDate.equals(date)
                && this.startTime.isBefore(to)
                && this.endTime.isAfter(from);
    }

    public Driver getDriver() { return driver; }
    public Vehicle getVehicle() { return vehicle; }
    public LocalDate getShiftDate() { return shiftDate; }
    public LocalTime getStartTime() { return startTime; }
    public LocalTime getEndTime() { return endTime; }
    public ShiftStatus getStatus() { return status; }

    public Long getDriverId() { return driver != null ? driver.getId() : null; }
    public Long getVehicleId() { return vehicle != null ? vehicle.getId() : null; }
    public Long getDriverHubLocationId() { return driver != null ? driver.getHubLocationId() : null; }
}
