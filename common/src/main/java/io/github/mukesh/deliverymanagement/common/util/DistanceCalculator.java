package io.github.mukesh.deliverymanagement.common.util;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;

public final class DistanceCalculator {

    public static final double MAX_DISTANCE_KM = 400.0;
    private static final double EARTH_RADIUS_KM = 6371.0;

    private DistanceCalculator() {}

    /** Straight-line distance between two GPS coordinates using the Haversine formula. */
    public static double haversineKm(double lat1, double lon1, double lat2, double lon2) {
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        return EARTH_RADIUS_KM * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
    }

    public static double haversineKm(BigDecimal lat1, BigDecimal lon1,
                                     BigDecimal lat2, BigDecimal lon2) {
        return haversineKm(lat1.doubleValue(), lon1.doubleValue(),
                           lat2.doubleValue(), lon2.doubleValue());
    }

    /**
     * Throws 400 if the distance exceeds the 500km single-trip limit.
     */
    public static void validateMaxRange(double distanceKm) {
        if (distanceKm > MAX_DISTANCE_KM) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    String.format("Distance %.0f km exceeds the %.0f km limit for a single trip.",
                            distanceKm, MAX_DISTANCE_KM));
        }
    }
}
