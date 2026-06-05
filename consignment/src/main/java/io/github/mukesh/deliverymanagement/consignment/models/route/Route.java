package io.github.mukesh.deliverymanagement.consignment.models.route;

import io.github.mukesh.deliverymanagement.common.entity.BaseEntity;
import io.github.mukesh.deliverymanagement.location.models.Location;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.math.BigDecimal;

/**
 * A Route defines a three-point fuel delivery path:
 *   Source → Hub → Terminal
 *
 * distance_km = straight-line Source→Terminal.
 * multiDay    = true when distance > 500km; the journey is split:
 *               Day 1: Source → Hub (one driver)
 *               Day 2: Hub   → Terminal (another driver)
 */
@Entity
@Table(name = "routes")
public class Route extends BaseEntity {

    @Column(nullable = false)
    private String name;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "source_id", nullable = false)
    private Location source;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "hub_id", nullable = false)
    private Location hub;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "terminal_id", nullable = false)
    private Location terminal;

    @Column(name = "distance_km", precision = 10, scale = 2)
    private BigDecimal distanceKm;

    @Column(name = "multi_day", nullable = false)
    private boolean multiDay;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private RouteStatus status;

    protected Route() {}

    public Route(String name, Location source, Location hub, Location terminal,
                 BigDecimal distanceKm, boolean multiDay) {
        this.name = name;
        this.source = source;
        this.hub = hub;
        this.terminal = terminal;
        this.distanceKm = distanceKm;
        this.multiDay = multiDay;
        this.status = RouteStatus.ACTIVE;
    }

    public String getName() { return name; }
    public Location getSource() { return source; }
    public Location getHub() { return hub; }
    public Location getTerminal() { return terminal; }
    public BigDecimal getDistanceKm() { return distanceKm; }
    public boolean isMultiDay() { return multiDay; }
    public RouteStatus getStatus() { return status; }
}
