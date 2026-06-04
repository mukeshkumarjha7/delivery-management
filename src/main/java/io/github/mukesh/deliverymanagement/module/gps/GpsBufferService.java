package io.github.mukesh.deliverymanagement.module.gps;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Redis-backed GPS buffer.
 *
 * Two key patterns per vehicle:
 *   gps:current:{vehicleId}  – latest position (TTL 2 h), used for real-time fleet status
 *   gps:buffer:{vehicleId}   – list of all pings since last flush, drained every 5 min by the cron job
 */
@Service
public class GpsBufferService {

    private static final String CURRENT_PREFIX = "gps:current:";
    private static final String BUFFER_PREFIX  = "gps:buffer:";
    private static final Duration CURRENT_TTL  = Duration.ofHours(2);
    private static final Duration BUFFER_TTL   = Duration.ofHours(1);

    @Autowired
    private StringRedisTemplate redisTemplate;

    @Autowired
    private ObjectMapper objectMapper;

    /** Store a GPS ping. Writes to both the current-position key and the buffer list. */
    public void buffer(GpsPingDto ping) {
        String json = toJson(ping);
        // Update latest known position
        redisTemplate.opsForValue().set(CURRENT_PREFIX + ping.vehicleId(), json, CURRENT_TTL);
        // Append to the buffer list for later DB persistence
        String bufferKey = BUFFER_PREFIX + ping.vehicleId();
        redisTemplate.opsForList().rightPush(bufferKey, json);
        redisTemplate.expire(bufferKey, BUFFER_TTL);
    }

    /** Read the latest known position for a vehicle (does not hit the DB). */
    public Optional<GpsPingDto> getCurrentPosition(Long vehicleId) {
        String json = redisTemplate.opsForValue().get(CURRENT_PREFIX + vehicleId);
        return Optional.ofNullable(json).map(this::fromJson);
    }

    /**
     * Atomically drain all buffered pings for a vehicle.
     * Called by the cron job; clears the list after reading.
     */
    public List<GpsPingDto> drainBuffer(Long vehicleId) {
        String key = BUFFER_PREFIX + vehicleId;
        List<String> raw = redisTemplate.opsForList().range(key, 0, -1);
        if (raw == null || raw.isEmpty()) return Collections.emptyList();
        redisTemplate.delete(key);
        return raw.stream().map(this::fromJson).collect(Collectors.toList());
    }

    /** Return vehicle IDs that currently have buffered GPS data waiting to be flushed. */
    public Set<Long> vehicleIdsWithBuffer() {
        Set<String> keys = redisTemplate.keys(BUFFER_PREFIX + "*");
        if (keys == null) return Collections.emptySet();
        return keys.stream()
                .map(k -> Long.parseLong(k.replace(BUFFER_PREFIX, "")))
                .collect(Collectors.toSet());
    }

    private String toJson(GpsPingDto ping) {
        try {
            return objectMapper.writeValueAsString(ping);
        } catch (JsonProcessingException e) {
            throw new RuntimeException("Failed to serialise GpsPingDto", e);
        }
    }

    private GpsPingDto fromJson(String json) {
        try {
            return objectMapper.readValue(json, GpsPingDto.class);
        } catch (JsonProcessingException e) {
            throw new RuntimeException("Failed to deserialise GpsPingDto", e);
        }
    }
}
