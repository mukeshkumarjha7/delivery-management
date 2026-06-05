package io.github.mukesh.deliverymanagement.auth;

import io.github.mukesh.deliverymanagement.common.controller.ApiRoutes;
import io.github.mukesh.deliverymanagement.common.exception.ResourceNotFoundException;
import io.github.mukesh.deliverymanagement.user.dto.UserCacheDto;
import io.github.mukesh.deliverymanagement.user.service.UserCacheService;
import io.github.mukesh.deliverymanagement.common.UserRole;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@Component
@Order(2)
public class RoleCheckFilter extends OncePerRequestFilter {

    @Autowired
    private UserCacheService userCacheService;

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !request.getServletPath().startsWith(ApiRoutes.API_PREFIX);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        Long userId = (Long) request.getAttribute(ApiRoutes.ATTR_USER_ID);
        if (userId == null) {
            reject(response, HttpServletResponse.SC_UNAUTHORIZED, "Unauthenticated");
            return;
        }

        UserCacheDto user;
        try {
            user = userCacheService.get(userId);
        } catch (ResourceNotFoundException e) {
            reject(response, HttpServletResponse.SC_UNAUTHORIZED, "User not found");
            return;
        }

        request.setAttribute(ApiRoutes.ATTR_USER_ROLE, user.role().name());

        if (request.getServletPath().startsWith(ApiRoutes.ADMIN_PREFIX)
                && user.role() != UserRole.ADMIN) {
            reject(response, HttpServletResponse.SC_FORBIDDEN, "Admin access required");
            return;
        }

        chain.doFilter(request, response);
    }

    private void reject(HttpServletResponse response, int status, String message) throws IOException {
        response.setStatus(status);
        response.setContentType("application/json");
        response.getWriter().write("{\"success\":false,\"message\":\"" + message + "\"}");
    }
}
