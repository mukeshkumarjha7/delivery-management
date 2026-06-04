package io.github.mukesh.deliverymanagement.module.driver;

public record DriverCacheDto(
        Long driverId,
        String name,
        String phone,
        Long userId,
        String email,
        Long activeShiftId,
        String vehiclePlateNumber
) {}
