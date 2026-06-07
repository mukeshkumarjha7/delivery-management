package io.github.mukesh.deliverymanagement.consignment.models.trip;

import io.github.mukesh.deliverymanagement.common.entity.BaseEntity;
import io.github.mukesh.deliverymanagement.consignment.models.route.Route;
import io.github.mukesh.deliverymanagement.driver.models.Driver;
import io.github.mukesh.deliverymanagement.location.models.Location;
import io.github.mukesh.deliverymanagement.shift.models.Shift;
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

/**
 * A Trip is one executed leg of a Route on a specific date by a single driver + vehicle.
 *
 * Single-day route  → one Trip  (source → terminal)
 * Multi-day route   → two Trips (source → hub, then hub → terminal)
 *
 * Vehicle availability for the next trip is determined by looking at the most recent
 * non-cancelled trip for each vehicle: if its toLocation matches the new trip's
 * fromLocation and the time windows do not overlap, the vehicle is available.
 */
@Entity
@Table(name = "trips")
public class Trip extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "route_id", nullable = false)
    private Route route;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "driver_id", nullable = false)
    private Driver driver;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "vehicle_id")
    private Vehicle vehicle;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "from_location_id", nullable = false)
    private Location fromLocation;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "to_location_id", nullable = false)
    private Location toLocation;

    @Column(name = "trip_date", nullable = false)
    private LocalDate tripDate;

    @Column(name = "start_time")
    private LocalTime startTime;

    @Column(name = "end_time")
    private LocalTime endTime;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TripStatus status;

    /** The driver's shift covering this trip leg. Nullable — may be linked after creation. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "shift_id")
    private Shift shift;

    /** The order this trip is fulfilling. Stored as a plain ID to avoid a cross-module entity import. */
    @Column(name = "order_id")
    private Long orderId;

    protected Trip() {}

    public Trip(Route route, Driver driver, Vehicle vehicle,
                Location fromLocation, Location toLocation,
                LocalDate tripDate, LocalTime startTime, LocalTime endTime) {
        this.route = route;
        this.driver = driver;
        this.vehicle = vehicle;
        this.fromLocation = fromLocation;
        this.toLocation = toLocation;
        this.tripDate = tripDate;
        this.startTime = startTime;
        this.endTime = endTime;
        this.status = TripStatus.PLANNED;
    }

    public void assignVehicle(Vehicle vehicle) { this.vehicle = vehicle; }
    public void assignShift(Shift shift)       { this.shift = shift; }
    public void assignOrder(Long orderId)      { this.orderId = orderId; }
    public void start()    { this.status = TripStatus.IN_PROGRESS; }
    public void complete() { this.status = TripStatus.COMPLETED; }
    public void cancel()   { this.status = TripStatus.CANCELLED; }

    public Route getRoute()           { return route; }
    public Driver getDriver()         { return driver; }
    public Vehicle getVehicle()       { return vehicle; }
    public Location getFromLocation() { return fromLocation; }
    public Location getToLocation()   { return toLocation; }
    public LocalDate getTripDate()    { return tripDate; }
    public LocalTime getStartTime()   { return startTime; }
    public LocalTime getEndTime()     { return endTime; }
    public TripStatus getStatus()     { return status; }
    public Shift getShift()           { return shift; }
    public Long getOrderId()          { return orderId; }
}
