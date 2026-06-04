package io.github.mukesh.deliverymanagement.common.cache;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;

import java.time.Duration;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Generic Redis cache base class. All Redis operations in the system must go
 * through this wrapper — no module may import Spring Redis types directly.
 *
 * Subclasses implement three abstract methods:
 *   keyPrefix()  – namespace, e.g. "user", "gps"
 *   defaultTtl() – Duration.ZERO means no expiry
 *   type()       – concrete Class<T> for JSON deserialisation
 *
 * Two storage patterns are supported within one subclass:
 *
 *   Value  – single JSON blob   (get / put / evict / exists)
 *   List   – append-only buffer (listPush / listDrainAll)
 *
 * Both patterns can share the same key namespace via distinct id prefixes.
 * Example in GpsBufferService (keyPrefix = "gps"):
 *   put("current:42", ping)     → Redis key "gps:current:42"
 *   listPush("buffer:42", ping) → Redis key "gps:buffer:42"
 */
public abstract class GenericRedisCache<T> {

    @Autowired
    private StringRedisTemplate redisTemplate;

    @Autowired
    private ObjectMapper objectMapper;

    protected abstract String keyPrefix();

    protected abstract Duration defaultTtl();

    protected abstract Class<T> type();

    // ── Value operations ──────────────────────────────────────────────────────

    public Optional<T> get(String id) {
        String json = redisTemplate.opsForValue().get(buildKey(id));
        return Optional.ofNullable(json).map(this::fromJson);
    }

    public void put(String id, T value) {
        put(id, value, defaultTtl());
    }

    public void put(String id, T value, Duration ttl) {
        String json = toJson(value);
        if (ttl.isZero()) {
            redisTemplate.opsForValue().set(buildKey(id), json);
        } else {
            redisTemplate.opsForValue().set(buildKey(id), json, ttl);
        }
    }

    public void evict(String id) {
        redisTemplate.delete(buildKey(id));
    }

    public boolean exists(String id) {
        return Boolean.TRUE.equals(redisTemplate.hasKey(buildKey(id)));
    }

    // ── List operations (buffer / queue pattern) ──────────────────────────────

    /**
     * Appends a value to a Redis list and (re)sets its TTL.
     * Use for high-frequency writes that are drained in batches.
     */
    protected void listPush(String id, T value, Duration ttl) {
        String key = buildKey(id);
        redisTemplate.opsForList().rightPush(key, toJson(value));
        if (!ttl.isZero()) {
            redisTemplate.expire(key, ttl);
        }
    }

    protected void listPush(String id, T value) {
        listPush(id, value, defaultTtl());
    }

    /**
     * Reads all entries from a list then deletes it (drain pattern).
     *
     * Note: LRANGE + DEL are two separate commands, not atomic.
     * For strict exactly-once guarantees replace with a Lua script.
     */
    protected List<T> listDrainAll(String id) {
        String key = buildKey(id);
        List<String> raw = redisTemplate.opsForList().range(key, 0, -1);
        if (raw == null || raw.isEmpty()) return Collections.emptyList();
        redisTemplate.delete(key);
        return raw.stream().map(this::fromJson).collect(Collectors.toList());
    }

    protected long listSize(String id) {
        Long size = redisTemplate.opsForList().size(buildKey(id));
        return size != null ? size : 0L;
    }

    // ── Key discovery ─────────────────────────────────────────────────────────

    /**
     * Returns all full Redis keys whose id-segment matches the given glob pattern.
     *
     * E.g. scanKeys("buffer:*") with keyPrefix "gps" → {"gps:buffer:1", "gps:buffer:2", …}
     *
     * Uses KEYS — fine for dev/low cardinality. Swap to SCAN cursor for large key sets.
     */
    protected Set<String> scanKeys(String idPattern) {
        Set<String> keys = redisTemplate.keys(keyPrefix() + ":" + idPattern);
        return keys != null ? keys : Collections.emptySet();
    }

    // ── Key builder ───────────────────────────────────────────────────────────

    protected final String buildKey(String id) {
        return keyPrefix() + ":" + id;
    }

    // ── JSON helpers (private — keep Redis details inside this class) ─────────

    private String toJson(T value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException e) {
            throw new RuntimeException("Cache serialisation failed [" + keyPrefix() + "]", e);
        }
    }

    private T fromJson(String json) {
        try {
            return objectMapper.readValue(json, type());
        } catch (JsonProcessingException e) {
            throw new RuntimeException("Cache deserialisation failed [" + keyPrefix() + "]", e);
        }
    }
}
