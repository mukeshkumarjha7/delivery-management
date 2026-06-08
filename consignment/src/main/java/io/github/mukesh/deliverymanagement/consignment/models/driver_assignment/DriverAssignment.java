package io.github.mukesh.deliverymanagement.consignment.models.driver_assignment;

import com.fasterxml.jackson.annotation.JsonIgnore;
import io.github.mukesh.deliverymanagement.common.entity.BaseEntity;
import io.github.mukesh.deliverymanagement.driver.models.Driver;
import io.github.mukesh.deliverymanagement.location.models.Location;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/** Records which drivers are assigned to cover a particular location (source or hub). */
@Entity
@Table(name = "driver_assignments")
public class DriverAssignment extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "location_id", nullable = false)
    @JsonIgnore
    private Location location;

    @Column(name = "location_id", insertable = false, updatable = false)
    private Long locationId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "driver_id", nullable = false)
    @JsonIgnore
    private Driver driver;

    @Column(name = "driver_id", insertable = false, updatable = false)
    private Long driverId;

    protected DriverAssignment() {}

    public DriverAssignment(Location location, Driver driver) {
        this.location = location;
        this.driver = driver;
    }

    @JsonIgnore public Location getLocation() { return location; }
    @JsonIgnore public Driver getDriver()     { return driver; }
    public Long getLocationId()               { return locationId; }
    public Long getDriverId()                 { return driverId; }
}
