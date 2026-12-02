package com.fleetops.vehicle.dto;

import com.fleetops.vehicle.Vehicle;
import com.fleetops.vehicle.VehicleStatus;

import java.math.BigDecimal;
import java.time.LocalDate;

public record VehicleResponse(
        Long id,
        String vin,
        String licensePlate,
        String make,
        String model,
        Integer year,
        String vehicleType,
        VehicleStatus status,
        BigDecimal odometerKm,
        LocalDate insuranceExpiry,
        LocalDate registrationExpiry
) {
    public static VehicleResponse from(Vehicle v) {
        return new VehicleResponse(v.id, v.vin, v.licensePlate, v.make, v.model, v.year, v.vehicleType,
                v.status, v.odometerKm, v.insuranceExpiry, v.registrationExpiry);
    }
}
