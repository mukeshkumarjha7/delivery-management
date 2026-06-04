package io.github.mukesh.deliverymanagement.common.controller;

import org.springframework.web.bind.annotation.RequestMapping;

/**
 * Base for all routes that require authentication Base on the under /api/**.
 */
@RequestMapping(ApiRoutes.API_PREFIX)
public abstract class AuthenticatedApiController extends BaseApiController {
}
