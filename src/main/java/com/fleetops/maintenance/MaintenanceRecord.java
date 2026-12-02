package com.fleetops.maintenance;

import com.fleetops.vehicle.Vehicle;
import io.quarkus.hibernate.orm.panache.PanacheEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "maintenance_records")
public class MaintenanceRecord extends PanacheEntity {

    @Column(name = "organization_id", nullable = false)
    public Long organizationId;

    @ManyToOne(optional = false)
    @JoinColumn(name = "vehicle_id")
    public Vehicle vehicle;

    @NotBlank
    @Column(name = "maintenance_type", nullable = false)
    public String maintenanceType;

    @Column
    public String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    public MaintenanceStatus status = MaintenanceStatus.SCHEDULED;

    @NotNull
    @Column(name = "scheduled_date", nullable = false)
    public LocalDate scheduledDate;

    @Column(name = "completed_date")
    public LocalDate completedDate;

    @Column(name = "odometer_at_service")
    public BigDecimal odometerAtService;

    @Column
    public BigDecimal cost;

    @Column(name = "next_due_odometer")
    public BigDecimal nextDueOdometer;

    @Column(name = "next_due_date")
    public LocalDate nextDueDate;

    @Column(name = "created_at", nullable = false)
    public Instant createdAt = Instant.now();

    @Column(name = "updated_at", nullable = false)
    public Instant updatedAt = Instant.now();
}
