package io.github.mukesh.deliverymanagement.user.service;

import io.github.mukesh.deliverymanagement.common.exception.ResourceNotFoundException;
import io.github.mukesh.deliverymanagement.user.models.User;
import io.github.mukesh.deliverymanagement.common.UserRole;
import io.github.mukesh.deliverymanagement.user.persistence.UserPersistence;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

@Service
public class UserService {

    @Autowired
    private UserPersistence userPersistence;

    @Autowired
    private BCryptPasswordEncoder passwordEncoder;

    @Autowired
    private UserCacheService userCacheService;

    @Transactional(readOnly = true)
    public Page<User> findAll(Pageable pageable) {
        return userPersistence.findAll(pageable);
    }

    @Transactional(readOnly = true)
    public User findById(Long id) {
        return userPersistence.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User", id));
    }

    @Transactional(readOnly = true)
    public Optional<User> findByEmail(String email) {
        return userPersistence.findByEmail(email);
    }

    @Transactional
    public User create(String email, String plainPassword, UserRole role) {
        if (userPersistence.existsByEmail(email)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "User with email " + email + " already exists");
        }
        String hash = passwordEncoder.encode(plainPassword);
        return userPersistence.save(new User(email, hash, role));
    }

    @Transactional
    public User updatePassword(Long id, String newPlainPassword) {
        User user = findById(id);
        user.updatePassword(passwordEncoder.encode(newPlainPassword));
        User saved = userPersistence.save(user);
        userCacheService.invalidate(id);
        return saved;
    }

    @Transactional
    public void delete(Long id) {
        findById(id);
        userPersistence.delete(id);
        userCacheService.invalidate(id);
    }
}
