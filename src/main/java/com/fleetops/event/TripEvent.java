package com.fleetops.event;

import java.time.Instant;
import java.util.UUID;

public record TripEvent(
        String eventId,
        Long organizationId,
        Long tripId,
        Long vehicleId,
        Long driverId,
        String type, // SCHEDULED | STARTED | COMPLETED | CANCELLED
        Instant occurredAt
) {
    public static TripEvent of(Long organizationId, Long tripId, Long vehicleId, Long driverId, String type) {
        return new TripEvent(UUID.randomUUID().toString(), organizationId, tripId, vehicleId, driverId, type, Instant.now());
    }
}
