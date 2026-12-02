package com.fleetops.trip.dto;

import com.fleetops.trip.Trip;
import com.fleetops.trip.TripStatus;

import java.math.BigDecimal;
import java.time.Instant;

public record TripResponse(
        Long id,
        Long vehicleId,
        Long driverId,
        String origin,
        String destination,
        BigDecimal plannedDistanceKm,
        BigDecimal actualDistanceKm,
        TripStatus status,
        Instant scheduledStart,
        Instant scheduledEnd,
        Instant actualStart,
        Instant actualEnd
) {
    public static TripResponse from(Trip t) {
        return new TripResponse(t.id, t.vehicle.id, t.driver.id, t.origin, t.destination, t.plannedDistanceKm,
                t.actualDistanceKm, t.status, t.scheduledStart, t.scheduledEnd, t.actualStart, t.actualEnd);
    }
}
