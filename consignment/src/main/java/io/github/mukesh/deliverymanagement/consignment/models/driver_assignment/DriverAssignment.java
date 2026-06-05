package io.github.mukesh.deliverymanagement.consignment.models.driver_assignment;

import io.github.mukesh.deliverymanagement.common.entity.BaseEntity;
import io.github.mukesh.deliverymanagement.driver.models.Driver;
import io.github.mukesh.deliverymanagement.location.models.Location;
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
    private Location location;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "driver_id", nullable = false)
    private Driver driver;

    protected DriverAssignment() {}

    public DriverAssignment(Location location, Driver driver) {
        this.location = location;
        this.driver = driver;
    }

    public Location getLocation() { return location; }
    public Driver getDriver() { return driver; }
}
