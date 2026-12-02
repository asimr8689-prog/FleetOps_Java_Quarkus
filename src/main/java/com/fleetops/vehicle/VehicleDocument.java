package com.fleetops.vehicle;

import io.quarkus.hibernate.orm.panache.PanacheEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "vehicle_documents")
public class VehicleDocument extends PanacheEntity {

    @ManyToOne(optional = false)
    public Vehicle vehicle;

    @NotBlank
    @Column(name = "document_type", nullable = false)
    public String documentType;

    @Column(name = "reference_no")
    public String referenceNo;

    @Column(name = "issued_at")
    public LocalDate issuedAt;

    @NotNull
    @Column(name = "expires_at", nullable = false)
    public LocalDate expiresAt;

    @Column(name = "created_at", nullable = false)
    public Instant createdAt = Instant.now();
}
