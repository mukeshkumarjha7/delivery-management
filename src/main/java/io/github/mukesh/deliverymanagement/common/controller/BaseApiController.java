package io.github.mukesh.deliverymanagement.common.controller;

/**
 * Base controller for all API endpoints.
 *
 * Planned additions in later phases:
 *  - Extract current user from request header / Redis session cache
 *  - Enforce role-based access control
 *  - Inject correlation ID for distributed tracing
 */
public abstract class BaseApiController {

    protected static final String API_BASE = "/api";
}
