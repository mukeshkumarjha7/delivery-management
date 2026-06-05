package io.github.mukesh.deliverymanagement.common.service;

import io.github.mukesh.deliverymanagement.common.exception.ForbiddenException;

public abstract class BaseService {

    /**
     * Throws ForbiddenException if the caller is not an admin and does not match
     * the user assigned to the resource being mutated.
     */
    protected void assertOwnerOrAdmin(Long assignedUserId, Long currentUserId, boolean isAdmin) {
        if (isAdmin) return;
        if (!currentUserId.equals(assignedUserId)) {
            throw new ForbiddenException();
        }
    }
}
