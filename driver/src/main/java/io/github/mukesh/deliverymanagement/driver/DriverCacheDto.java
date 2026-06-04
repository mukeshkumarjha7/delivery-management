package io.github.mukesh.deliverymanagement.driver;

public record DriverCacheDto(
        Long driverId,
        String name,
        String phone,
        Long userId,
        String email
) {}
