package io.github.mukesh.deliverymanagement.common.controller;

/**
 * Base for routes that do not require authentication.
 * These are served at the root level (e.g. /signin, /signout),
 * outside the /api prefix, so the AuthFilter naturally skips them.
 */
public abstract class UnauthenticatedApiController extends BaseApiController {
}
