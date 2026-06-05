package io.github.mukesh.deliverymanagement.driver.service;

import io.github.mukesh.deliverymanagement.common.cache.GenericRedisCache;
import io.github.mukesh.deliverymanagement.driver.persistence.DriverPersistence;
import io.github.mukesh.deliverymanagement.driver.dto.DriverCacheDto;
import io.github.mukesh.deliverymanagement.driver.models.Driver;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.Duration;

/**
 * Caches driver profile data.
 * Does not include shift/vehicle info — that lives in the shift module's bounded context.
 * TTL: 15 minutes.
 */
@Service
public class DriverCacheService extends GenericRedisCache<DriverCacheDto> {

    @Autowired
    private DriverPersistence driverPersistence;

    @Override
    protected String keyPrefix() { return "driver"; }

    @Override
    protected Duration defaultTtl() { return Duration.ofMinutes(15); }

    @Override
    protected Class<DriverCacheDto> type() { return DriverCacheDto.class; }

    public DriverCacheDto getOrLoad(Long driverId) {
        return get(driverId.toString()).orElseGet(() -> {
            Driver driver = driverPersistence.findById(driverId)
                    .orElseThrow(() -> new RuntimeException("Driver not found: " + driverId));
            return loadAndCache(driver);
        });
    }

    public void invalidate(Long driverId) {
        evict(driverId.toString());
    }

    private DriverCacheDto loadAndCache(Driver driver) {
        String email = driver.getUser() != null ? driver.getUser().getEmail() : null;
        Long userId = driver.getUser() != null ? driver.getUser().getId() : null;
        DriverCacheDto dto = new DriverCacheDto(
                driver.getId(), driver.getName(), driver.getPhone(), userId, email);
        put(driver.getId().toString(), dto);
        return dto;
    }
}
