package io.github.mukesh.deliverymanagement.user.persistence;

import io.github.mukesh.deliverymanagement.common.UserRole;
import io.github.mukesh.deliverymanagement.user.models.User;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserPersistenceImplTest {

    @Mock private UserRepository userRepository;
    @InjectMocks private UserPersistenceImpl impl;

    private User user() { return new User("d@test.com", "hash", UserRole.DRIVER); }

    @Test
    void findAll_delegatesToRepository() {
        var page = new PageImpl<>(List.of(user()));
        when(userRepository.findAll(PageRequest.of(0, 10))).thenReturn(page);
        assertThat(impl.findAll(PageRequest.of(0, 10))).isEqualTo(page);
    }

    @Test
    void findById_delegatesToRepository() {
        User u = user();
        when(userRepository.findById(1L)).thenReturn(Optional.of(u));
        assertThat(impl.findById(1L)).contains(u);
    }

    @Test
    void findById_notFound_returnsEmpty() {
        when(userRepository.findById(99L)).thenReturn(Optional.empty());
        assertThat(impl.findById(99L)).isEmpty();
    }

    @Test
    void findByEmail_delegatesToRepository() {
        User u = user();
        when(userRepository.findByEmail("d@test.com")).thenReturn(Optional.of(u));
        assertThat(impl.findByEmail("d@test.com")).contains(u);
    }

    @Test
    void existsByEmail_delegatesToRepository() {
        when(userRepository.existsByEmail("d@test.com")).thenReturn(true);
        assertThat(impl.existsByEmail("d@test.com")).isTrue();
    }

    @Test
    void save_delegatesToRepository() {
        User u = user();
        when(userRepository.save(u)).thenReturn(u);
        assertThat(impl.save(u)).isEqualTo(u);
    }

    @Test
    void delete_delegatesToRepository() {
        impl.delete(1L);
        verify(userRepository).deleteById(1L);
    }
}
