package io.github.mukesh.deliverymanagement.user.dto;

import io.github.mukesh.deliverymanagement.common.UserRole;

public record UserCacheDto(
        Long id,
        String email,
        UserRole role
) {}
