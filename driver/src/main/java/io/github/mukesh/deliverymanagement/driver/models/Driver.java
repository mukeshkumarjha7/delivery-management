package io.github.mukesh.deliverymanagement.driver.models;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import io.github.mukesh.deliverymanagement.common.entity.BaseEntity;
import io.github.mukesh.deliverymanagement.user.models.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "drivers")
public class Driver extends BaseEntity {

    @Column(nullable = false)
    private String name;

    @Column(name = "license_number", nullable = false, unique = true)
    private String licenseNumber;

    private String phone;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private DriverStatus status;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id")
    @JsonIgnore
    private User user;

    @Column(name = "user_id", insertable = false, updatable = false)
    private Long userId;

    @Column(name = "hub_location_id")
    private Long hubLocationId;

    protected Driver() {}

    @JsonCreator
    public Driver(
            @JsonProperty("name") String name,
            @JsonProperty("licenseNumber") String licenseNumber,
            @JsonProperty("phone") String phone) {
        this.name = name;
        this.licenseNumber = licenseNumber;
        this.phone = phone;
        this.status = DriverStatus.ACTIVE;
    }

    public void assignUser(User user) {
        this.user = user;
    }

    public void assignHub(Long hubLocationId) {
        this.hubLocationId = hubLocationId;
    }

    public void update(String name, String phone, DriverStatus status) {
        this.name = name;
        this.phone = phone;
        this.status = status;
    }

    public void updateLicense(String licenseNumber) {
        this.licenseNumber = licenseNumber;
    }

    public String getName() { return name; }
    public String getLicenseNumber() { return licenseNumber; }
    public String getPhone() { return phone; }
    public DriverStatus getStatus() { return status; }
    @JsonIgnore public User getUser() { return user; }
    public Long getUserId()           { return userId; }
    public Long getHubLocationId() { return hubLocationId; }
}
