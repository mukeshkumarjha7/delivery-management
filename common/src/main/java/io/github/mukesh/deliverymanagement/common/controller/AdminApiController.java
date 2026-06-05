package io.github.mukesh.deliverymanagement.common.controller;

import org.springframework.web.bind.annotation.RequestMapping;

/**
 * Base for endpoints that require ADMIN role.
 * RoleCheckFilter enforces the role; this class only adds the /admin path prefix.
 */
@RequestMapping("/admin")
public abstract class AdminApiController extends AuthenticatedApiController {
}
