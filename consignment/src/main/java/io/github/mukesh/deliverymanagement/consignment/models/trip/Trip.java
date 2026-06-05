package io.github.mukesh.deliverymanagement.consignment.models.trip;

import io.github.mukesh.deliverymanagement.common.entity.BaseEntity;
import io.github.mukesh.deliverymanagement.consignment.models.route.Route;
import io.github.mukesh.deliverymanagement.driver.models.Driver;
import io.github.mukesh.deliverymanagement.location.models.Location;
import io.github.mukesh.deliverymanagement.shift.models.Shift;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.LocalDate;

/**
 * A Trip is one executed leg of a Route on a specific date by a single driver.
 *
 * Single-day route  → one Trip  (source → terminal)
 * Multi-day route   → two Trips (source → hub, then hub → terminal)
 *
 * toLocation is the key field for driver availability: it records where the
 * driver physically ends up, enabling the hub-return look-back queries.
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
    @JoinColumn(name = "from_location_id", nullable = false)
    private Location fromLocation;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "to_location_id", nullable = false)
    private Location toLocation;

    @Column(name = "trip_date", nullable = false)
    private LocalDate tripDate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TripStatus status;

    /** The shift covering this trip leg. Nullable — may be linked after creation. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "shift_id")
    private Shift shift;

    protected Trip() {}

    public Trip(Route route, Driver driver, Location fromLocation, Location toLocation, LocalDate tripDate) {
        this.route = route;
        this.driver = driver;
        this.fromLocation = fromLocation;
        this.toLocation = toLocation;
        this.tripDate = tripDate;
        this.status = TripStatus.PLANNED;
    }

    public void assignShift(Shift shift) { this.shift = shift; }
    public void start()    { this.status = TripStatus.IN_PROGRESS; }
    public void complete() { this.status = TripStatus.COMPLETED; }
    public void cancel()   { this.status = TripStatus.CANCELLED; }

    public Route getRoute()             { return route; }
    public Driver getDriver()           { return driver; }
    public Location getFromLocation()   { return fromLocation; }
    public Location getToLocation()     { return toLocation; }
    public LocalDate getTripDate()      { return tripDate; }
    public TripStatus getStatus()       { return status; }
    public Shift getShift()             { return shift; }
}
