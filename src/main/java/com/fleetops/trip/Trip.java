package com.fleetops.trip;

import com.fleetops.driver.Driver;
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

@Entity
@Table(name = "trips")
public class Trip extends PanacheEntity {

    @Column(name = "organization_id", nullable = false)
    public Long organizationId;

    @ManyToOne(optional = false)
    @JoinColumn(name = "vehicle_id")
    public Vehicle vehicle;

    @ManyToOne(optional = false)
    @JoinColumn(name = "driver_id")
    public Driver driver;

    @NotBlank
    @Column(nullable = false)
    public String origin;

    @NotBlank
    @Column(nullable = false)
    public String destination;

    @NotNull
    @Column(name = "planned_distance_km", nullable = false)
    public BigDecimal plannedDistanceKm;

    @Column(name = "actual_distance_km")
    public BigDecimal actualDistanceKm;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    public TripStatus status = TripStatus.SCHEDULED;

    @NotNull
    @Column(name = "scheduled_start", nullable = false)
    public Instant scheduledStart;

    @NotNull
    @Column(name = "scheduled_end", nullable = false)
    public Instant scheduledEnd;

    @Column(name = "actual_start")
    public Instant actualStart;

    @Column(name = "actual_end")
    public Instant actualEnd;

    @Column(name = "created_at", nullable = false)
    public Instant createdAt = Instant.now();

    @Column(name = "updated_at", nullable = false)
    public Instant updatedAt = Instant.now();
}
