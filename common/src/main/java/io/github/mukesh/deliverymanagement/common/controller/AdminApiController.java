package io.github.mukesh.deliverymanagement.common.controller;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;

/**
 * Base for endpoints that require ADMIN role.
 * Enforces admin access on every handler via @ModelAttribute in addition to RoleCheckFilter.
 */
@RequestMapping("/admin")
public abstract class AdminApiController extends AuthenticatedApiController {

    @ModelAttribute
    public void validateAdmin(HttpServletRequest request) {
        assertAdmin(request);
    }
}
