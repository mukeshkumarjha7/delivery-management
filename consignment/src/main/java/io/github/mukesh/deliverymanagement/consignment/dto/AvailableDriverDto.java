package io.github.mukesh.deliverymanagement.consignment.dto;

import java.time.LocalDate;
import java.time.LocalTime;

public record AvailableDriverDto(
        Long driverId,
        String name,
        String phone,
        Long shiftId,
        LocalDate shiftDate,
        LocalTime shiftStartTime,
        LocalTime shiftEndTime,
        double distanceFromHubKm
) {}
