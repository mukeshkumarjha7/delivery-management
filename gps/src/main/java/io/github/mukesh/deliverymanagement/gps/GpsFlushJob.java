package io.github.mukesh.deliverymanagement.gps;

import io.github.mukesh.deliverymanagement.common.exception.ResourceNotFoundException;
import io.github.mukesh.deliverymanagement.gps.dto.GpsPingDto;
import io.github.mukesh.deliverymanagement.gps.models.GpsLocation;
import io.github.mukesh.deliverymanagement.gps.persistence.GpsLocationPersistence;
import io.github.mukesh.deliverymanagement.gps.service.GpsBufferService;
import io.github.mukesh.deliverymanagement.shift.models.Shift;
import io.github.mukesh.deliverymanagement.shift.service.ShiftService;
import io.github.mukesh.deliverymanagement.vehicle.models.Vehicle;
import io.github.mukesh.deliverymanagement.vehicle.service.VehicleService;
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
    private VehicleService vehicleService;

    @Autowired
    private ShiftService shiftService;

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

            try {
                Vehicle vehicle = vehicleService.findById(vehicleId);
                for (GpsPingDto ping : pings) {
                    Shift shift = null;
                    if (ping.shiftId() != null) {
                        try {
                            shift = shiftService.findById(ping.shiftId());
                        } catch (ResourceNotFoundException e) {
                            // shift no longer exists — persist ping without shift reference
                        }
                    }
                    gpsLocationPersistence.save(new GpsLocation(
                            vehicle, shift,
                            ping.latitude(), ping.longitude(),
                            ping.recordedAt() != null ? ping.recordedAt() : Instant.now()
                    ));
                }
            } catch (ResourceNotFoundException e) {
                // vehicle no longer exists — discard its buffered pings
            }
        }
    }
}
