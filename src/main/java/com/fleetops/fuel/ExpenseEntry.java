package com.fleetops.fuel;

import com.fleetops.vehicle.Vehicle;
import io.quarkus.hibernate.orm.panache.PanacheEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "expense_entries")
public class ExpenseEntry extends PanacheEntity {

    @Column(name = "organization_id", nullable = false)
    public Long organizationId;

    @ManyToOne(optional = false)
    @JoinColumn(name = "vehicle_id")
    public Vehicle vehicle;

    @Enumerated(EnumType.STRING)
    @Column(name = "expense_type", nullable = false)
    public ExpenseType expenseType;

    @PositiveOrZero
    @Column(nullable = false)
    public BigDecimal amount;

    @NotNull
    @Column(name = "incurred_at", nullable = false)
    public Instant incurredAt;

    @Column
    public String note;

    @Column(name = "created_at", nullable = false)
    public Instant createdAt = Instant.now();
}
