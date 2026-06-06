package io.github.mukesh.deliverymanagement.user.controller;

import io.github.mukesh.deliverymanagement.common.UserRole;
import io.github.mukesh.deliverymanagement.user.models.User;
import io.github.mukesh.deliverymanagement.user.service.UserService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserControllerTest {

    @Mock private UserService userService;
    @InjectMocks private UserController controller;

    @Test
    void findAll_returns200() {
        when(userService.findAll(PageRequest.of(0, 10))).thenReturn(new PageImpl<>(List.of()));
        assertThat(controller.findAll(0, 10).getStatusCode().value()).isEqualTo(200);
    }

    @Test
    void findById_returns200() {
        User u = new User("d@test.com", "hash", UserRole.DRIVER);
        when(userService.findById(1L)).thenReturn(u);
        assertThat(controller.findById(1L).getStatusCode().value()).isEqualTo(200);
    }

    @Test
    void create_returns201() {
        User u = new User("d@test.com", "hash", UserRole.DRIVER);
        when(userService.create("d@test.com", "secret", UserRole.DRIVER)).thenReturn(u);

        var resp = controller.create(Map.of("email", "d@test.com", "password", "secret", "role", "DRIVER"));

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.CREATED);
    }

    @Test
    void create_defaultsToDriverRole() {
        User u = new User("d@test.com", "hash", UserRole.DRIVER);
        when(userService.create("d@test.com", "secret", UserRole.DRIVER)).thenReturn(u);

        controller.create(Map.of("email", "d@test.com", "password", "secret"));

        verify(userService).create("d@test.com", "secret", UserRole.DRIVER);
    }

    @Test
    void create_asAdmin_createsAdminUser() {
        User u = new User("a@test.com", "hash", UserRole.ADMIN);
        when(userService.create("a@test.com", "secret", UserRole.ADMIN)).thenReturn(u);

        var resp = controller.create(Map.of("email", "a@test.com", "password", "secret", "role", "ADMIN"));

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        verify(userService).create("a@test.com", "secret", UserRole.ADMIN);
    }

    @Test
    void delete_returns200() {
        doNothing().when(userService).delete(1L);
        var resp = controller.delete(1L);
        assertThat(resp.getStatusCode().value()).isEqualTo(200);
        assertThat(resp.getBody().message()).isEqualTo("User deleted");
        verify(userService).delete(1L);
    }
}
