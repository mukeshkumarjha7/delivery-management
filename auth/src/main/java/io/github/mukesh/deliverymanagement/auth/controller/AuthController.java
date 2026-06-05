package io.github.mukesh.deliverymanagement.auth.controller;

import io.github.mukesh.deliverymanagement.common.controller.UnauthenticatedApiController;
import io.github.mukesh.deliverymanagement.common.response.ApiResponse;
import io.github.mukesh.deliverymanagement.user.models.User;
import io.github.mukesh.deliverymanagement.user.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;
import java.util.Optional;

@RestController
public class AuthController extends UnauthenticatedApiController {

    @Autowired
    private UserService userService;

    @Autowired
    private BCryptPasswordEncoder passwordEncoder;

    /**
     * POST /signin
     * Body: { "email": "...", "password": "..." }
     * Returns X-User-Id to include in subsequent authenticated requests.
     */
    @PostMapping("/signin")
    public ResponseEntity<ApiResponse<Map<String, String>>> signIn(@RequestBody Map<String, String> body) {
        String email = body.get("email");
        String password = body.get("password");

        if (email == null || email.isBlank() || password == null || password.isBlank()) {
            return ResponseEntity.badRequest()
                    .body(ApiResponse.error("email and password are required"));
        }

        Optional<User> userOpt = userService.findByEmail(email);
        if (userOpt.isEmpty() || !passwordEncoder.matches(password, userOpt.get().getPasswordHash())) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(ApiResponse.error("Invalid email or password"));
        }

        User user = userOpt.get();
        return ResponseEntity.ok(ApiResponse.ok(
                Map.of("X-User-Id", user.getId().toString(), "role", user.getRole().name())
        ));
    }

    /**
     * POST /signout
     * Stub — when session/cookie auth is introduced, invalidate the session here.
     */
    @PostMapping("/signout")
    public ResponseEntity<ApiResponse<Void>> signOut() {
        return ResponseEntity.ok(ApiResponse.ok("Signed out successfully", null));
    }
}
