package com.fleetops.fuel.dto;

import com.fleetops.fuel.ExpenseType;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

import java.math.BigDecimal;
import java.time.Instant;

public record ExpenseRequest(
        @NotNull Long vehicleId,
        @NotNull ExpenseType expenseType,
        @NotNull @PositiveOrZero BigDecimal amount,
        @NotNull Instant incurredAt,
        String note
) {
}
