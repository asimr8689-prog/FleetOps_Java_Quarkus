package com.fleetops.event;

import com.fleetops.vehicle.VehicleStatus;

import java.time.Instant;
import java.util.UUID;

/**
 * Published whenever a vehicle changes status. {@code eventId} is used by
 * consumers to de-duplicate redelivered/retried messages (see
 * {@link ProcessedEventGuard}).
 */
public record VehicleStatusEvent(
        String eventId,
        Long organizationId,
        Long vehicleId,
        VehicleStatus previousStatus,
        VehicleStatus newStatus,
        Instant occurredAt
) {
    public static VehicleStatusEvent of(Long organizationId, Long vehicleId, VehicleStatus previous, VehicleStatus next) {
        return new VehicleStatusEvent(UUID.randomUUID().toString(), organizationId, vehicleId, previous, next, Instant.now());
    }
}
