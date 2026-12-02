package com.fleetops.organization;

import io.quarkus.hibernate.orm.panache.PanacheEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotBlank;

import java.time.Instant;

@Entity
@Table(name = "organizations")
public class Organization extends PanacheEntity {

    @NotBlank
    @Column(nullable = false, unique = true)
    public String name;

    @NotBlank
    @Column(nullable = false, unique = true)
    public String slug;

    @Column(name = "created_at", nullable = false)
    public Instant createdAt = Instant.now();
}
