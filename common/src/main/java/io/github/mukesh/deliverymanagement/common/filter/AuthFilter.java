package io.github.mukesh.deliverymanagement.common.filter;

import io.github.mukesh.deliverymanagement.common.controller.ApiRoutes;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@Component
@Order(1)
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
        String header = request.getHeader(AUTH_HEADER);
        if (header == null || header.isBlank()) {
            reject(response, "Missing or empty " + AUTH_HEADER + " header");
            return;
        }
        Long userId;
        try {
            userId = Long.parseLong(header);
        } catch (NumberFormatException e) {
            reject(response, "Invalid " + AUTH_HEADER + " header — must be a numeric user id");
            return;
        }
        request.setAttribute(ApiRoutes.ATTR_USER_ID, userId);
        chain.doFilter(request, response);
    }

    private void reject(HttpServletResponse response, String message) throws IOException {
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType("application/json");
        response.getWriter().write("{\"success\":false,\"message\":\"" + message + "\"}");
    }
}
