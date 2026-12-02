package com.fleetops.driver;

import com.fleetops.vehicle.Vehicle;
import io.quarkus.hibernate.orm.panache.PanacheEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "drivers")
public class Driver extends PanacheEntity {

    @Column(name = "organization_id", nullable = false)
    public Long organizationId;

    @NotBlank
    @Column(name = "full_name", nullable = false)
    public String fullName;

    @NotBlank
    @Column(nullable = false)
    public String phone;

    @Column
    public String email;

    @NotBlank
    @Column(name = "license_number", nullable = false)
    public String licenseNumber;

    @NotNull
    @Column(name = "license_expiry", nullable = false)
    public LocalDate licenseExpiry;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    public DriverAvailability availability = DriverAvailability.AVAILABLE;

    @ManyToOne
    @jakarta.persistence.JoinColumn(name = "current_vehicle_id")
    public Vehicle currentVehicle;

    @Column(name = "created_at", nullable = false)
    public Instant createdAt = Instant.now();

    @Column(name = "updated_at", nullable = false)
    public Instant updatedAt = Instant.now();
}
