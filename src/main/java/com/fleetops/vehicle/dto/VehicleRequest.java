package com.fleetops.vehicle.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

public record VehicleRequest(
        @NotBlank String vin,
        @NotBlank String licensePlate,
        @NotBlank String make,
        @NotBlank String model,
        @NotNull @Min(1980) @Max(2100) Integer year,
        @NotBlank String vehicleType,
        LocalDate insuranceExpiry,
        LocalDate registrationExpiry
) {
}
