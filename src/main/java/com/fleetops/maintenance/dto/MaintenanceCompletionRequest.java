package com.fleetops.maintenance.dto;

import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record MaintenanceCompletionRequest(
        @NotNull BigDecimal odometerAtService,
        @NotNull BigDecimal cost,
        BigDecimal nextDueOdometer,
        java.time.LocalDate nextDueDate
) {
}
