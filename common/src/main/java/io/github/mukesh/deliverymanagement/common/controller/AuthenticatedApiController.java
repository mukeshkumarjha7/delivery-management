package io.github.mukesh.deliverymanagement.common.controller;

import io.github.mukesh.deliverymanagement.common.UserRole;
import io.github.mukesh.deliverymanagement.common.exception.ForbiddenException;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.RequestMapping;

@RequestMapping(ApiRoutes.API_PREFIX)
public abstract class AuthenticatedApiController extends BaseApiController {

    protected Long currentUserId(HttpServletRequest request) {
        return (Long) request.getAttribute(ApiRoutes.ATTR_USER_ID);
    }

    protected String currentUserRole(HttpServletRequest request) {
        return (String) request.getAttribute(ApiRoutes.ATTR_USER_ROLE);
    }

    protected boolean isAdmin(HttpServletRequest request) {
        return UserRole.ADMIN.name().equals(currentUserRole(request));
    }

    /** Throws ForbiddenException (→ HTTP 403) if the caller is not ADMIN. */
    protected void assertAdmin(HttpServletRequest request) {
        if (!isAdmin(request)) throw new ForbiddenException();
    }
}
