package io.github.mukesh.deliverymanagement.tracking.service;

import io.github.mukesh.deliverymanagement.common.exception.ResourceNotFoundException;
import io.github.mukesh.deliverymanagement.shift.service.ShiftService;
import io.github.mukesh.deliverymanagement.shift.models.ShiftStatus;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class TrackingLocationService {

    @Autowired private TrackingBufferService trackingBufferService;
    @Autowired private ShiftService shiftService;

    /** True when the shift exists and is currently ACTIVE. Used to gate incoming tracking pings. */
    public boolean isShiftActive(Long shiftId) {
        try {
            return shiftService.findById(shiftId).getStatus() == ShiftStatus.ACTIVE;
        } catch (ResourceNotFoundException e) {
            return false;
        }
    }
}
