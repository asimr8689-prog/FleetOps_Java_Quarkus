package com.fleetops.maintenance.dto;

import com.fleetops.maintenance.MaintenanceRecord;
import com.fleetops.maintenance.MaintenanceStatus;

import java.math.BigDecimal;
import java.time.LocalDate;

public record MaintenanceResponse(
        Long id,
        Long vehicleId,
        String maintenanceType,
        String description,
        MaintenanceStatus status,
        LocalDate scheduledDate,
        LocalDate completedDate,
        BigDecimal odometerAtService,
        BigDecimal cost,
        BigDecimal nextDueOdometer,
        LocalDate nextDueDate
) {
    public static MaintenanceResponse from(MaintenanceRecord r) {
        return new MaintenanceResponse(r.id, r.vehicle.id, r.maintenanceType, r.description, r.status,
                r.scheduledDate, r.completedDate, r.odometerAtService, r.cost, r.nextDueOdometer, r.nextDueDate);
    }
}
