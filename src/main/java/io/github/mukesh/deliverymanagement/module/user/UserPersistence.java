package io.github.mukesh.deliverymanagement.module.user;

import java.util.List;
import java.util.Optional;

public interface UserPersistence {

    List<User> findAll();

    Optional<User> findById(Long id);

    Optional<User> findByEmail(String email);

    boolean existsByEmail(String email);

    User save(User user);
}
