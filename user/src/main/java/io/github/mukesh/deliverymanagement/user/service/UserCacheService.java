package io.github.mukesh.deliverymanagement.user.service;

import io.github.mukesh.deliverymanagement.common.cache.GenericRedisCache;
import io.github.mukesh.deliverymanagement.common.exception.ResourceNotFoundException;
import io.github.mukesh.deliverymanagement.user.dto.UserCacheDto;
import io.github.mukesh.deliverymanagement.user.models.User;
import io.github.mukesh.deliverymanagement.user.persistence.UserPersistence;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.Duration;

/**
 * Caches user identity data (id, email, role).
 * Avoids repeated DB lookups for requests that only need to verify who the caller is.
 * TTL: 30 minutes.
 *
 * Depends on UserPersistence (not UserService) to avoid a circular dependency:
 * UserService → UserCacheService → UserPersistence (no cycle).
 */
@Service
public class UserCacheService extends GenericRedisCache<UserCacheDto> {

    @Autowired
    private UserPersistence userPersistence;

    @Override
    protected String keyPrefix() { return "user"; }

    @Override
    protected Duration defaultTtl() { return Duration.ofMinutes(30); }

    @Override
    protected Class<UserCacheDto> type() { return UserCacheDto.class; }

    /** Returns cached user data, loading from DB on a cache miss. */
    public UserCacheDto get(Long userId) {
        return get(userId.toString()).orElseGet(() -> {
            User user = userPersistence.findById(userId)
                    .orElseThrow(() -> new ResourceNotFoundException("User", userId));
            UserCacheDto dto = new UserCacheDto(user.getId(), user.getEmail(), user.getRole());
            put(userId.toString(), dto);
            return dto;
        });
    }

    public void invalidate(Long userId) {
        evict(userId.toString());
    }
}
