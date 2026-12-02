package com.fleetops.fuel;

import com.fleetops.driver.Driver;
import com.fleetops.vehicle.Vehicle;
import io.quarkus.hibernate.orm.panache.PanacheEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "fuel_entries")
public class FuelEntry extends PanacheEntity {

    @Column(name = "organization_id", nullable = false)
    public Long organizationId;

    @ManyToOne(optional = false)
    @JoinColumn(name = "vehicle_id")
    public Vehicle vehicle;

    @ManyToOne
    @JoinColumn(name = "driver_id")
    public Driver driver;

    @NotNull
    @Column(name = "purchased_at", nullable = false)
    public Instant purchasedAt;

    @Positive
    @Column(name = "quantity_liters", nullable = false)
    public BigDecimal quantityLiters;

    @PositiveOrZero
    @Column(nullable = false)
    public BigDecimal cost;

    @NotNull
    @Column(name = "odometer_km", nullable = false)
    public BigDecimal odometerKm;

    @Column(name = "station_name")
    public String stationName;

    @Column(name = "created_at", nullable = false)
    public Instant createdAt = Instant.now();
}
