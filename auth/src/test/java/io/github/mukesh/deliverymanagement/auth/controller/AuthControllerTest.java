package io.github.mukesh.deliverymanagement.auth.controller;

import io.github.mukesh.deliverymanagement.common.UserRole;
import io.github.mukesh.deliverymanagement.user.models.User;
import io.github.mukesh.deliverymanagement.user.service.UserService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthControllerTest {

    @Mock private UserService userService;
    @Mock private BCryptPasswordEncoder passwordEncoder;
    @InjectMocks private AuthController controller;

    private User makeUser(Long id) {
        User u = new User("admin@test.com", "$2a$hash", UserRole.ADMIN);
        ReflectionTestUtils.setField(u, "id", id);
        return u;
    }

    @Test
    void signIn_validCredentials_returns200WithUserId() {
        User user = makeUser(1L);
        when(userService.findByEmail("admin@test.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("secret", "$2a$hash")).thenReturn(true);

        var resp = controller.signIn(Map.of("email", "admin@test.com", "password", "secret"));

        assertThat(resp.getStatusCode().value()).isEqualTo(200);
        assertThat(resp.getBody().data()).containsEntry("X-User-Id", "1");
        assertThat(resp.getBody().data()).containsEntry("role", "ADMIN");
    }

    @Test
    void signIn_wrongPassword_returns401() {
        User user = makeUser(1L);
        when(userService.findByEmail("admin@test.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("wrong", "$2a$hash")).thenReturn(false);

        var resp = controller.signIn(Map.of("email", "admin@test.com", "password", "wrong"));

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(resp.getBody().success()).isFalse();
    }

    @Test
    void signIn_unknownEmail_returns401() {
        when(userService.findByEmail("unknown@test.com")).thenReturn(Optional.empty());

        var resp = controller.signIn(Map.of("email", "unknown@test.com", "password", "secret"));

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void signIn_missingEmail_returns400() {
        var resp = controller.signIn(Map.of("password", "secret"));

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(resp.getBody().message()).contains("email");
    }

    @Test
    void signIn_missingPassword_returns400() {
        var resp = controller.signIn(Map.of("email", "admin@test.com"));

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void signOut_returns200() {
        var resp = controller.signOut();
        assertThat(resp.getStatusCode().value()).isEqualTo(200);
        assertThat(resp.getBody().message()).isEqualTo("Signed out successfully");
    }
}
