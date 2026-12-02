package com.fleetops.fuel.dto;

import java.math.BigDecimal;

public record VehicleExpenseReport(
        Long vehicleId,
        BigDecimal totalFuelCost,
        BigDecimal totalFuelLiters,
        BigDecimal totalOtherExpenses,
        BigDecimal totalCost,
        BigDecimal averageFuelEfficiencyKmPerLiter
) {
}
