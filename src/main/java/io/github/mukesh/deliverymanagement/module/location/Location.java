package io.github.mukesh.deliverymanagement.module.location;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import io.github.mukesh.deliverymanagement.common.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;

@Entity
@Table(name = "locations")
public class Location extends BaseEntity {

    @Column(nullable = false, unique = true)
    private String name;

    private String address;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private LocationType type;

    protected Location() {}

    @JsonCreator
    public Location(
            @JsonProperty("name") String name,
            @JsonProperty("address") String address,
            @JsonProperty("type") LocationType type) {
        this.name = name;
        this.address = address;
        this.type = type;
    }

    public void update(String name, String address) {
        this.name = name;
        this.address = address;
    }

    public String getName() { return name; }
    public String getAddress() { return address; }
    public LocationType getType() { return type; }
}
