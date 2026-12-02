package com.fleetops.fuel.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;

import java.math.BigDecimal;
import java.time.Instant;

public record FuelEntryRequest(
        @NotNull Long vehicleId,
        Long driverId,
        @NotNull Instant purchasedAt,
        @NotNull @Positive BigDecimal quantityLiters,
        @NotNull @PositiveOrZero BigDecimal cost,
        @NotNull BigDecimal odometerKm,
        String stationName
) {
}
