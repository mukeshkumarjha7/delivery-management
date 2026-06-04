package io.github.mukesh.deliverymanagement.module.driver;

import io.github.mukesh.deliverymanagement.common.cache.GenericRedisCache;
import io.github.mukesh.deliverymanagement.module.shift.Shift;
import io.github.mukesh.deliverymanagement.module.shift.ShiftPersistence;
import io.github.mukesh.deliverymanagement.module.shift.ShiftStatus;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.Duration;

/**
 * Caches driver profile data along with their active shift and vehicle.
 * Reduces repeated joins across drivers → shifts → vehicles on hot read paths.
 * TTL: 15 minutes.
 */
@Service
public class DriverCacheService extends GenericRedisCache<DriverCacheDto> {

    @Autowired
    private DriverPersistence driverPersistence;

    @Autowired
    private ShiftPersistence shiftPersistence;

    @Override
    protected String keyPrefix() { return "driver"; }

    @Override
    protected Duration defaultTtl() { return Duration.ofMinutes(15); }

    @Override
    protected Class<DriverCacheDto> type() { return DriverCacheDto.class; }

    /** Returns cached driver data, loading from DB on a cache miss. */
    public DriverCacheDto getOrLoad(Long driverId) {
        return get(driverId.toString()).orElseGet(() -> {
            Driver driver = driverPersistence.findById(driverId)
                    .orElseThrow(() -> new RuntimeException("Driver not found: " + driverId));
            return loadAndCache(driver);
        });
    }

    public DriverCacheDto refresh(Long driverId) {
        Driver driver = driverPersistence.findById(driverId)
                .orElseThrow(() -> new RuntimeException("Driver not found: " + driverId));
        evict(driverId.toString());
        return loadAndCache(driver);
    }

    public void invalidate(Long driverId) {
        evict(driverId.toString());
    }

    private DriverCacheDto loadAndCache(Driver driver) {
        Shift activeShift = shiftPersistence.findByStatus(ShiftStatus.ACTIVE)
                .stream()
                .filter(s -> s.getDriver().getId().equals(driver.getId()))
                .findFirst()
                .orElse(null);

        String email = driver.getUser() != null ? driver.getUser().getEmail() : null;
        Long shiftId = activeShift != null ? activeShift.getId() : null;
        String plate = activeShift != null ? activeShift.getVehicle().getPlateNumber() : null;

        DriverCacheDto dto = new DriverCacheDto(
                driver.getId(), driver.getName(), driver.getPhone(),
                driver.getUser() != null ? driver.getUser().getId() : null,
                email, shiftId, plate);
        put(driver.getId().toString(), dto);
        return dto;
    }
}
