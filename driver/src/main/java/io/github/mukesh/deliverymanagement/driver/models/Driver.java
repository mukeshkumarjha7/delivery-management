package io.github.mukesh.deliverymanagement.driver.models;

import com.fasterxml.jackson.annotation.JsonCreator;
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
    private User user;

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

    public void update(String name, String phone, DriverStatus status) {
        this.name = name;
        this.phone = phone;
        this.status = status;
    }

    public String getName() { return name; }
    public String getLicenseNumber() { return licenseNumber; }
    public String getPhone() { return phone; }
    public DriverStatus getStatus() { return status; }
    public User getUser() { return user; }
}
