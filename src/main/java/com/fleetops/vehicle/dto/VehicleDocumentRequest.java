package com.fleetops.vehicle.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

public record VehicleDocumentRequest(
        @NotBlank String documentType,
        String referenceNo,
        LocalDate issuedAt,
        @NotNull LocalDate expiresAt
) {
}
