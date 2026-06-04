package io.github.mukesh.deliverymanagement.module.gps;

import io.github.mukesh.deliverymanagement.module.shift.ShiftPersistence;
import io.github.mukesh.deliverymanagement.module.vehicle.VehiclePersistence;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Set;

/**
 * Flushes buffered GPS pings from Redis into the database every 5 minutes.
 *
 * Real-time fleet status is served from Redis (gps:current:{vehicleId}).
 * This job only handles durable persistence for historical queries and audits.
 */
@Component
public class GpsPersistenceJob {

    @Autowired
    private GpsBufferService gpsBufferService;

    @Autowired
    private GpsLocationPersistence gpsLocationPersistence;

    @Autowired
    private VehiclePersistence vehiclePersistence;

    @Autowired
    private ShiftPersistence shiftPersistence;

    @Scheduled(cron = "${gps.flush.cron}")
    @Transactional
    public void flush() {
        Set<Long> vehicleIds = gpsBufferService.vehicleIdsWithBuffer();
        if (vehicleIds.isEmpty()) return;

        for (Long vehicleId : vehicleIds) {
            List<GpsPingDto> pings = gpsBufferService.drainBuffer(vehicleId);
            if (pings.isEmpty()) continue;

            vehiclePersistence.findById(vehicleId).ifPresent(vehicle -> {
                for (GpsPingDto ping : pings) {
                    var shift = ping.shiftId() != null
                            ? shiftPersistence.findById(ping.shiftId()).orElse(null)
                            : null;
                    gpsLocationPersistence.save(new GpsLocation(
                            vehicle, shift,
                            ping.latitude(), ping.longitude(),
                            ping.recordedAt() != null ? ping.recordedAt() : Instant.now()
                    ));
                }
            });
        }
    }
}
