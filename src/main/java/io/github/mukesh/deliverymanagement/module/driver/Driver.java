package io.github.mukesh.deliverymanagement.module.driver;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import io.github.mukesh.deliverymanagement.common.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;

@Entity
@Table(name = "drivers")
public class Driver extends BaseEntity {

    @Column(nullable = false)
    private String name;

    @Column(name = "license_number", nullable = false, unique = true)
    private String licenseNumber;

    private String phone;

    private String email;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private DriverStatus status;

    protected Driver() {}

    @JsonCreator
    public Driver(
            @JsonProperty("name") String name,
            @JsonProperty("licenseNumber") String licenseNumber,
            @JsonProperty("phone") String phone,
            @JsonProperty("email") String email) {
        this.name = name;
        this.licenseNumber = licenseNumber;
        this.phone = phone;
        this.email = email;
        this.status = DriverStatus.ACTIVE;
    }

    public void update(String name, String phone, String email, DriverStatus status) {
        this.name = name;
        this.phone = phone;
        this.email = email;
        this.status = status;
    }

    public String getName() { return name; }
    public String getLicenseNumber() { return licenseNumber; }
    public String getPhone() { return phone; }
    public String getEmail() { return email; }
    public DriverStatus getStatus() { return status; }
}
