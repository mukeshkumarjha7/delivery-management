package io.github.mukesh.deliverymanagement.consignment.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record DispatchResultDto(
        Long routeId,
        String routeName,
        boolean multiDay,
        List<LegResult> legs
) {
    public record LegResult(
            int day,
            LocalDate date,
            String fromLocation,
            String toLocation,
            List<TripAssignment> trips
    ) {}

    /** One Trip record created — one driver driving one vehicle carrying one product. */
    public record TripAssignment(
            Long tripId,
            Long shiftId,
            Long driverId,
            String driverName,
            Long vehicleId,
            String vehiclePlate,
            Long productId,
            BigDecimal quantity
    ) {}
}
