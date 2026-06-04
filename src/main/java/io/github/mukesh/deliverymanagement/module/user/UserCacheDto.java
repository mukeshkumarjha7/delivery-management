package io.github.mukesh.deliverymanagement.module.user;

public record UserCacheDto(
        Long id,
        String email,
        UserRole role
) {}
