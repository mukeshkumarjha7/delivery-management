package io.github.mukesh.deliverymanagement.tracking.service;

import io.github.mukesh.deliverymanagement.common.cache.GenericRedisCache;
import io.github.mukesh.deliverymanagement.tracking.dto.TrackingPingDto;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Redis-backed tracking buffer — extends GenericRedisCache so no Redis class is
 * imported or used outside the common module.
 *
 * Key layout under the "tracking" namespace:
 *   tracking:current:{vehicleId}  – latest ping (TTL 20 min) for real-time fleet position
 *   tracking:buffer:{vehicleId}   – ordered list of all pings since last flush (TTL 1 h)
 *
 * The cron job (TrackingFlushJob) calls drainBuffer() every 5 minutes to persist
 * the buffer list to the database.
 */
@Service
public class TrackingBufferService extends GenericRedisCache<TrackingPingDto> {

    private static final Duration CURRENT_TTL = Duration.ofMinutes(20);
    private static final Duration BUFFER_TTL  = Duration.ofMinutes(60);

    @Override
    protected String keyPrefix() { return "tracking"; }

    @Override
    protected Duration defaultTtl() { return BUFFER_TTL; }

    @Override
    protected Class<TrackingPingDto> type() { return TrackingPingDto.class; }

    /**
     * Records a tracking ping:
     *  – updates "tracking:current:{vehicleId}" (latest position, used for real-time fleet status)
     *  – appends to "tracking:buffer:{vehicleId}" (queued for DB persistence)
     */
    public void buffer(TrackingPingDto ping) {
        put("current:" + ping.vehicleId(), ping, CURRENT_TTL);
        listPush("buffer:" + ping.vehicleId(), ping, BUFFER_TTL);
    }

    /** Returns the latest known position for a vehicle without hitting the DB. */
    public Optional<TrackingPingDto> getCurrentPosition(Long vehicleId) {
        return get("current:" + vehicleId);
    }

    /**
     * Drains and returns all buffered pings for a vehicle.
     * Clears the buffer list after reading (used by the cron job).
     */
    public List<TrackingPingDto> drainBuffer(Long vehicleId) {
        return listDrainAll("buffer:" + vehicleId);
    }

    /** Returns the IDs of all vehicles that have at least one buffered ping. */
    public Set<Long> vehicleIdsWithBuffer() {
        String bufferPrefix = keyPrefix() + ":buffer:";
        return scanKeys("buffer:*").stream()
                .map(key -> Long.parseLong(key.replace(bufferPrefix, "")))
                .collect(Collectors.toSet());
    }
}
