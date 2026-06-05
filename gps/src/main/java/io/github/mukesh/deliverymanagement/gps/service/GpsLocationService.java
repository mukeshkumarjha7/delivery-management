package io.github.mukesh.deliverymanagement.gps.service;

import io.github.mukesh.deliverymanagement.common.exception.ResourceNotFoundException;
import io.github.mukesh.deliverymanagement.gps.dto.FleetStatusDto;
import io.github.mukesh.deliverymanagement.gps.dto.GpsPingDto;
import io.github.mukesh.deliverymanagement.shift.service.ShiftService;
import io.github.mukesh.deliverymanagement.shift.models.ShiftStatus;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
public class GpsLocationService {

    @Autowired
    private GpsBufferService gpsBufferService;

    @Autowired
    private ShiftService shiftService;

    @Transactional(readOnly = true)
    public boolean isShiftActive(Long shiftId) {
        try {
            return shiftService.findById(shiftId).getStatus() == ShiftStatus.ACTIVE;
        } catch (ResourceNotFoundException e) {
            return false;
        }
    }

    /**
     * Fleet status: one entry per active shift, current position read from Redis.
     * Falls back to null lat/long if no GPS ping has been received yet.
     */
    @Transactional(readOnly = true)
    public List<FleetStatusDto> getFleetStatus() {
        return shiftService.findActive().stream()
                .filter(shift -> shift.getVehicle() != null)
                .map(shift -> {
                    Optional<GpsPingDto> pos = gpsBufferService.getCurrentPosition(
                            shift.getVehicle().getId());
                    return new FleetStatusDto(
                            shift.getId(),
                            shift.getVehicle().getId(),
                            shift.getVehicle().getPlateNumber(),
                            shift.getDriver().getId(),
                            shift.getDriver().getName(),
                            pos.map(GpsPingDto::latitude).orElse(null),
                            pos.map(GpsPingDto::longitude).orElse(null),
                            pos.map(GpsPingDto::recordedAt).orElse(null)
                    );
                })
                .toList();
    }
}
