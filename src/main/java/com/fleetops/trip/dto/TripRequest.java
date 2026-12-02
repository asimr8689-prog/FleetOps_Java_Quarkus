package com.fleetops.trip.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;
import java.time.Instant;

public record TripRequest(
        @NotNull Long vehicleId,
        @NotNull Long driverId,
        @NotBlank String origin,
        @NotBlank String destination,
        @NotNull @Positive BigDecimal plannedDistanceKm,
        @NotNull Instant scheduledStart,
        @NotNull Instant scheduledEnd
) {
}
