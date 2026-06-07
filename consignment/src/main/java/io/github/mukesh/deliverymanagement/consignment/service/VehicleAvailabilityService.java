package io.github.mukesh.deliverymanagement.consignment.service;

import io.github.mukesh.deliverymanagement.consignment.persistence.trip.TripPersistence;
import io.github.mukesh.deliverymanagement.vehicle.models.Vehicle;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

@Service
public class VehicleAvailabilityService {

    @Autowired
    private TripPersistence tripPersistence;

    /**
     * Returns vehicles available to start a new trip from {@code sourceLocationId}
     * within the given time window.
     *
     * A vehicle is available when ALL of the following are true:
     *   1. Its most recent non-cancelled trip ended at {@code sourceLocationId}
     *      (the vehicle is physically present there).
     *   2. It has no trip on {@code date} whose time window overlaps [startTime, endTime).
     *      Overlap: existingStart < newEnd AND existingEnd > newStart.
     *
     * Example: vehicle V1 has a trip Mumbai→Nashik 06:00–14:00.
     *   • Request Nashik→Delhi at 12:00–20:00 → NOT available (12:00 < 14:00, overlap).
     *   • Request Nashik→Pune  at 14:00–22:00 → available (14:00 is NOT < 14:00, no overlap).
     */
    @Transactional(readOnly = true)
    public List<Vehicle> findAvailable(Long sourceLocationId,
                                       LocalDate date,
                                       LocalTime startTime,
                                       LocalTime endTime) {
        return tripPersistence.findAvailableVehiclesAt(sourceLocationId, date, startTime, endTime);
    }
}
