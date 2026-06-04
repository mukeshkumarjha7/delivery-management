package io.github.mukesh.deliverymanagement.common.filter;

import io.github.mukesh.deliverymanagement.common.controller.ApiRoutes;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * Enforces authentication for all /api/** routes.
 * Any route outside /api (e.g. /signin, /signout) is naturally skipped.
 *
 * Currently validates the X-User-Id header (stub).
 * Replace the check in doFilterInternal() with cookie / JWT / session logic
 * when real auth is introduced — no controller changes needed.
 */
@Component
public class AuthFilter extends OncePerRequestFilter {

    public static final String AUTH_HEADER = "X-User-Id";

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !request.getServletPath().startsWith(ApiRoutes.API_PREFIX);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        String userId = request.getHeader(AUTH_HEADER);
        if (userId == null || userId.isBlank()) {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.setContentType("application/json");
            response.getWriter().write(
                    "{\"success\":false,\"message\":\"Missing or empty " + AUTH_HEADER + " header\"}"
            );
            return;
        }
        chain.doFilter(request, response);
    }
}
