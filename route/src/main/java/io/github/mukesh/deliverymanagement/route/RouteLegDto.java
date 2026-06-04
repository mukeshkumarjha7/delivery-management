package io.github.mukesh.deliverymanagement.route;

import java.time.LocalDate;
import java.util.List;

/**
 * Represents one day's leg of a route together with the drivers available for it.
 *
 * Single-day route  → list contains 1 entry  (Source → Terminal)
 * Multi-day route   → list contains 2 entries (Source → Hub, Hub → Terminal)
 */
public record RouteLegDto(
        int day,
        LocalDate date,
        Long fromLocationId,
        String fromLocationName,
        Long toLocationId,
        String toLocationName,
        double distanceKm,
        List<AvailableDriverDto> availableDrivers
) {}
