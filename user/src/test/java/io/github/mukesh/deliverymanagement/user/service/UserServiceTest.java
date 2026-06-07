package io.github.mukesh.deliverymanagement.user.service;

import io.github.mukesh.deliverymanagement.common.UserRole;
import io.github.mukesh.deliverymanagement.common.exception.ResourceNotFoundException;
import io.github.mukesh.deliverymanagement.user.models.User;
import io.github.mukesh.deliverymanagement.user.persistence.UserPersistence;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserPersistence userPersistence;

    @Mock
    private BCryptPasswordEncoder passwordEncoder;

    @Mock
    private UserCacheService userCacheService;

    @InjectMocks
    private UserService userService;

    private User makeUser(Long id, String email) {
        User u = new User(email, "hash", UserRole.DRIVER);
        ReflectionTestUtils.setField(u, "id", id);
        return u;
    }

    @Test
    void findAll_returnsPaged() {
        Pageable pageable = PageRequest.of(0, 10);
        when(userPersistence.findAll(pageable))
                .thenReturn(new PageImpl<>(List.of(makeUser(1L, "a@b.com"))));

        assertThat(userService.findAll(pageable).getTotalElements()).isEqualTo(1);
    }

    @Test
    void findById_found() {
        User user = makeUser(1L, "a@b.com");
        when(userPersistence.findById(1L)).thenReturn(Optional.of(user));

        assertThat(userService.findById(1L).getEmail()).isEqualTo("a@b.com");
    }

    @Test
    void findById_notFound_throwsResourceNotFoundException() {
        when(userPersistence.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userService.findById(99L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void findByEmail_found() {
        User user = makeUser(1L, "a@b.com");
        when(userPersistence.findByEmail("a@b.com")).thenReturn(Optional.of(user));

        assertThat(userService.findByEmail("a@b.com")).isPresent();
    }

    @Test
    void findByEmail_notFound_returnsEmpty() {
        when(userPersistence.findByEmail("x@y.com")).thenReturn(Optional.empty());

        assertThat(userService.findByEmail("x@y.com")).isEmpty();
    }

    @Test
    void create_success() {
        when(userPersistence.existsByEmail("new@test.com")).thenReturn(false);
        when(passwordEncoder.encode("pass123")).thenReturn("$2a$hash");
        User saved = makeUser(1L, "new@test.com");
        when(userPersistence.save(any(User.class))).thenReturn(saved);

        User result = userService.create("new@test.com", "pass123", UserRole.DRIVER);

        assertThat(result.getEmail()).isEqualTo("new@test.com");
        verify(passwordEncoder).encode("pass123");
    }

    @Test
    void create_duplicateEmail_throws409() {
        when(userPersistence.existsByEmail("dup@test.com")).thenReturn(true);

        assertThatThrownBy(() -> userService.create("dup@test.com", "pass", UserRole.DRIVER))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("already exists");

        verify(userPersistence, never()).save(any());
    }

    @Test
    void create_adminRole_success() {
        when(userPersistence.existsByEmail("admin@test.com")).thenReturn(false);
        when(passwordEncoder.encode(anyString())).thenReturn("hash");
        User saved = makeUser(2L, "admin@test.com");
        when(userPersistence.save(any(User.class))).thenReturn(saved);

        User result = userService.create("admin@test.com", "adminpass", UserRole.ADMIN);

        assertThat(result).isNotNull();
    }

    @Test
    void updatePassword_success() {
        User user = makeUser(1L, "a@b.com");
        when(userPersistence.findById(1L)).thenReturn(Optional.of(user));
        when(passwordEncoder.encode("newpass")).thenReturn("$2a$newhash");
        when(userPersistence.save(user)).thenReturn(user);

        userService.updatePassword(1L, "newpass");

        verify(passwordEncoder).encode("newpass");
        verify(userPersistence).save(user);
    }

    @Test
    void updatePassword_userNotFound_throwsResourceNotFoundException() {
        when(userPersistence.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userService.updatePassword(99L, "pass"))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void delete_success() {
        when(userPersistence.findById(1L)).thenReturn(Optional.of(makeUser(1L, "a@b.com")));

        userService.delete(1L);

        verify(userPersistence).delete(1L);
    }

    @Test
    void delete_notFound_throwsResourceNotFoundException() {
        when(userPersistence.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userService.delete(99L))
                .isInstanceOf(ResourceNotFoundException.class);

        verify(userPersistence, never()).delete(any());
    }

    // ─── cache invalidation ───────────────────────────────────────────────────

    @Test
    void updatePassword_invalidatesCache() {
        User user = makeUser(1L, "a@b.com");
        when(userPersistence.findById(1L)).thenReturn(Optional.of(user));
        when(passwordEncoder.encode("newpass")).thenReturn("$2a$newhash");
        when(userPersistence.save(user)).thenReturn(user);

        userService.updatePassword(1L, "newpass");

        verify(userCacheService).invalidate(1L);
    }

    @Test
    void delete_invalidatesCache() {
        when(userPersistence.findById(1L)).thenReturn(Optional.of(makeUser(1L, "a@b.com")));

        userService.delete(1L);

        verify(userCacheService).invalidate(1L);
    }

    @Test
    void delete_notFound_doesNotInvalidateCache() {
        when(userPersistence.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userService.delete(99L))
                .isInstanceOf(ResourceNotFoundException.class);

        verify(userCacheService, never()).invalidate(any());
    }
}
