package io.github.mukesh.deliverymanagement.user;

public record UserCacheDto(
        Long id,
        String email,
        UserRole role
) {}
