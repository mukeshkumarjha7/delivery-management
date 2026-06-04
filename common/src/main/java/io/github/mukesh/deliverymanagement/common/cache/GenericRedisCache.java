package io.github.mukesh.deliverymanagement.common.cache;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;

import java.time.Duration;
import java.util.Optional;

/**
 * Generic Redis cache base class.
 *
 * Implementations define the key prefix, TTL, and value type.
 * All values are serialised as JSON strings.
 *
 * Usage:
 *   public class UserCacheService extends GenericRedisCache<UserCacheDto> {
 *       protected String keyPrefix()        { return "user"; }
 *       protected Duration defaultTtl()     { return Duration.ofMinutes(30); }
 *       protected Class<UserCacheDto> type() { return UserCacheDto.class; }
 *   }
 */
public abstract class GenericRedisCache<T> {

    @Autowired
    protected StringRedisTemplate redisTemplate;

    @Autowired
    protected ObjectMapper objectMapper;

    /** Redis key prefix, e.g. "user" → key "user:42" */
    protected abstract String keyPrefix();

    /** Cache TTL. Return Duration.ZERO to store without expiry. */
    protected abstract Duration defaultTtl();

    /** Concrete type used to deserialise cached JSON. */
    protected abstract Class<T> type();

    public Optional<T> get(String id) {
        String json = redisTemplate.opsForValue().get(buildKey(id));
        if (json == null) return Optional.empty();
        try {
            return Optional.of(objectMapper.readValue(json, type()));
        } catch (JsonProcessingException e) {
            return Optional.empty();
        }
    }

    public void put(String id, T value) {
        try {
            String json = objectMapper.writeValueAsString(value);
            Duration ttl = defaultTtl();
            if (ttl.isZero()) {
                redisTemplate.opsForValue().set(buildKey(id), json);
            } else {
                redisTemplate.opsForValue().set(buildKey(id), json, ttl);
            }
        } catch (JsonProcessingException e) {
            throw new RuntimeException("Failed to serialise cache value for key " + buildKey(id), e);
        }
    }

    public void evict(String id) {
        redisTemplate.delete(buildKey(id));
    }

    public boolean exists(String id) {
        return Boolean.TRUE.equals(redisTemplate.hasKey(buildKey(id)));
    }

    protected String buildKey(String id) {
        return keyPrefix() + ":" + id;
    }
}
