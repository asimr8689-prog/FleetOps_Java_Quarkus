package com.fleetops.event;

import java.time.Instant;
import java.util.UUID;

public record MaintenanceEvent(
        String eventId,
        Long organizationId,
        Long vehicleId,
        Long maintenanceRecordId,
        String type, // SCHEDULED | COMPLETED | UPCOMING_ALERT
        Instant occurredAt
) {
    public static MaintenanceEvent of(Long organizationId, Long vehicleId, Long maintenanceRecordId, String type) {
        return new MaintenanceEvent(UUID.randomUUID().toString(), organizationId, vehicleId, maintenanceRecordId, type, Instant.now());
    }
}
