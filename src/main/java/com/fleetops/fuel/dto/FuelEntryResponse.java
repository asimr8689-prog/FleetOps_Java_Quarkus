package com.fleetops.fuel.dto;

import com.fleetops.fuel.FuelEntry;

import java.math.BigDecimal;
import java.time.Instant;

public record FuelEntryResponse(
        Long id,
        Long vehicleId,
        Long driverId,
        Instant purchasedAt,
        BigDecimal quantityLiters,
        BigDecimal cost,
        BigDecimal odometerKm,
        String stationName,
        boolean flaggedDuplicate
) {
    public static FuelEntryResponse from(FuelEntry e, boolean flaggedDuplicate) {
        return new FuelEntryResponse(e.id, e.vehicle.id, e.driver != null ? e.driver.id : null, e.purchasedAt,
                e.quantityLiters, e.cost, e.odometerKm, e.stationName, flaggedDuplicate);
    }
}
