package io.github.mukesh.deliverymanagement.tracking;

import io.github.mukesh.deliverymanagement.common.exception.ResourceNotFoundException;
import io.github.mukesh.deliverymanagement.tracking.dto.TrackingPingDto;
import io.github.mukesh.deliverymanagement.tracking.models.TrackingLocation;
import io.github.mukesh.deliverymanagement.tracking.persistence.TrackingLocationPersistence;
import io.github.mukesh.deliverymanagement.tracking.service.TrackingBufferService;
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
 * Quartz job that flushes buffered tracking pings from Redis into the database.
 * Buffer is keyed by vehicleId. Each ping also carries a shiftId for DB linkage.
 */
@DisallowConcurrentExecution
@PersistJobDataAfterExecution
public class TrackingFlushJob implements Job {

    @Autowired private TrackingBufferService trackingBufferService;
    @Autowired private TrackingLocationPersistence trackingLocationPersistence;
    @Autowired private VehicleService vehicleService;
    @Autowired private ShiftService shiftService;

    @Override
    @Transactional
    public void execute(JobExecutionContext context) throws JobExecutionException {
        try {
            flush();
        } catch (Exception e) {
            throw new JobExecutionException("Tracking flush failed", e);
        }
    }

    private void flush() {
        Set<Long> vehicleIds = trackingBufferService.vehicleIdsWithBuffer();
        if (vehicleIds.isEmpty()) return;

        for (Long vehicleId : vehicleIds) {
            List<TrackingPingDto> pings = trackingBufferService.drainBuffer(vehicleId);
            if (pings.isEmpty()) continue;

            try {
                Vehicle vehicle = vehicleService.findById(vehicleId);
                for (TrackingPingDto ping : pings) {
                    Shift shift = null;
                    if (ping.shiftId() != null) {
                        try {
                            shift = shiftService.findById(ping.shiftId());
                        } catch (ResourceNotFoundException e) {
                            // shift deleted — persist ping without shift reference
                        }
                    }
                    trackingLocationPersistence.save(new TrackingLocation(
                            vehicle, shift,
                            ping.latitude(), ping.longitude(),
                            ping.recordedAt() != null ? ping.recordedAt() : Instant.now()
                    ));
                }
            } catch (ResourceNotFoundException e) {
                // vehicle deleted — discard its buffered pings
            }
        }
    }
}
