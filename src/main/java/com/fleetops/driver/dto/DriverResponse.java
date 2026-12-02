package com.fleetops.driver.dto;

import com.fleetops.driver.Driver;
import com.fleetops.driver.DriverAvailability;

import java.time.LocalDate;

public record DriverResponse(
        Long id,
        String fullName,
        String phone,
        String email,
        String licenseNumber,
        LocalDate licenseExpiry,
        DriverAvailability availability,
        Long currentVehicleId
) {
    public static DriverResponse from(Driver d) {
        return new DriverResponse(d.id, d.fullName, d.phone, d.email, d.licenseNumber, d.licenseExpiry,
                d.availability, d.currentVehicle != null ? d.currentVehicle.id : null);
    }
}
