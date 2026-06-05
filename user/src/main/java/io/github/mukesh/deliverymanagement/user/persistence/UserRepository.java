package io.github.mukesh.deliverymanagement.user.persistence;

import io.github.mukesh.deliverymanagement.user.models.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmail(String email);

    boolean existsByEmail(String email);
}
