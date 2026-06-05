package io.github.mukesh.deliverymanagement.consignment;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record RouteDto(
        Long id,
        String name,
        Long sourceId,
        String sourceName,
        Long hubId,
        String hubName,
        Long terminalId,
        String terminalName,
        BigDecimal distanceKm,
        boolean multiDay,
        RouteStatus status,
        List<LegDto> legs
) {

    public record LegDto(
            int day,
            LocalDate date,
            Long fromLocationId,
            String fromLocationName,
            Long toLocationId,
            String toLocationName,
            double legDistanceKm,
            List<AvailableDriverDto> availableDrivers
    ) {}

    static RouteDto from(Route r) {
        return new RouteDto(
                r.getId(), r.getName(),
                r.getSource().getId(), r.getSource().getName(),
                r.getHub().getId(), r.getHub().getName(),
                r.getTerminal().getId(), r.getTerminal().getName(),
                r.getDistanceKm(), r.isMultiDay(), r.getStatus(),
                List.of());
    }

    static RouteDto from(Route r, List<LegDto> legs) {
        return new RouteDto(
                r.getId(), r.getName(),
                r.getSource().getId(), r.getSource().getName(),
                r.getHub().getId(), r.getHub().getName(),
                r.getTerminal().getId(), r.getTerminal().getName(),
                r.getDistanceKm(), r.isMultiDay(), r.getStatus(),
                legs);
    }
}
