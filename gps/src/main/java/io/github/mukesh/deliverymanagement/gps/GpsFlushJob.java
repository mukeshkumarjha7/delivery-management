package io.github.mukesh.deliverymanagement.gps;

import io.github.mukesh.deliverymanagement.shift.ShiftPersistence;
import io.github.mukesh.deliverymanagement.vehicle.VehiclePersistence;
import org.quartz.DisallowConcurrentExecution;
import org.quartz.Job;
import org.quartz.JobExecutionContext;
import org.quartz.JobExecutionException;
import org.quartz.PersistJobDataAfterExecution;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Set;

/**
 * Quartz job that flushes buffered GPS pings from Redis into the database.
 *
 * Scheduled via GpsQuartzConfig (cron, every 5 minutes by default).
 * @DisallowConcurrentExecution ensures a running flush completes before the next fires.
 */
@DisallowConcurrentExecution
@PersistJobDataAfterExecution
public class GpsFlushJob implements Job {

    @Autowired
    private GpsBufferService gpsBufferService;

    @Autowired
    private GpsLocationPersistence gpsLocationPersistence;

    @Autowired
    private VehiclePersistence vehiclePersistence;

    @Autowired
    private ShiftPersistence shiftPersistence;

    @Override
    @Transactional
    public void execute(JobExecutionContext context) throws JobExecutionException {
        try {
            flush();
        } catch (Exception e) {
            throw new JobExecutionException("GPS flush failed", e);
        }
    }

    private void flush() {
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
