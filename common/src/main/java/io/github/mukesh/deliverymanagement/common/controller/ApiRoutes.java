package io.github.mukesh.deliverymanagement.common.controller;

public final class ApiRoutes {

    public static final String API_PREFIX   = "/api";
    public static final String ADMIN_PREFIX = API_PREFIX + "/admin";

    /** Request attribute keys set by the auth filter chain. */
    public static final String ATTR_USER_ID   = "currentUserId";
    public static final String ATTR_USER_ROLE = "currentUserRole";

    private ApiRoutes() {}
}
