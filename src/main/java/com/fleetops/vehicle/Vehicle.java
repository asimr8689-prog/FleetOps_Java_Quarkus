package com.fleetops.vehicle;

import io.quarkus.hibernate.orm.panache.PanacheEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "vehicles")
public class Vehicle extends PanacheEntity {

    @Column(name = "organization_id", nullable = false)
    public Long organizationId;

    @NotBlank
    @Column(nullable = false)
    public String vin;

    @NotBlank
    @Column(name = "license_plate", nullable = false)
    public String licensePlate;

    @NotBlank
    @Column(nullable = false)
    public String make;

    @NotBlank
    @Column(nullable = false)
    public String model;

    @NotNull
    @Column(nullable = false)
    public Integer year;

    @NotBlank
    @Column(name = "vehicle_type", nullable = false)
    public String vehicleType;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    public VehicleStatus status = VehicleStatus.AVAILABLE;

    @Column(name = "odometer_km", nullable = false)
    public BigDecimal odometerKm = BigDecimal.ZERO;

    @Column(name = "insurance_expiry")
    public LocalDate insuranceExpiry;

    @Column(name = "registration_expiry")
    public LocalDate registrationExpiry;

    @Column(name = "created_at", nullable = false)
    public Instant createdAt = Instant.now();

    @Column(name = "updated_at", nullable = false)
    public Instant updatedAt = Instant.now();
}
